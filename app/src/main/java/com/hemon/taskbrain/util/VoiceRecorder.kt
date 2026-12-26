package com.hemon.taskbrain.util

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * 轻量原生 16kHz 16-bit 单声道 WAV 录音器（供底部输入胶囊「按住说话 → 松手调 API 转文字」使用）
 * - 实时主线程回调归一化音量 0f..1f 驱动声波呼吸反馈
 * - 短于 450ms 自动丢弃防误触，满 60s 时安全停录并保留音频直至松手写出 WAV，绝不泄漏麦克风硬件
 */
class VoiceRecorder(private val context: Context) {

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val isRecording = AtomicBoolean(false)
    private val isCancelled = AtomicBoolean(false)

    @Volatile
    private var hasActiveSession = false
    private var workerThread: Thread? = null
    private var audioRecord: AudioRecord? = null
    private var pcmBuffer: ByteArrayOutputStream? = null
    private var startMillis: Long = 0L

    @SuppressLint("MissingPermission")
    fun start(onAmplitude: (Float) -> Unit): Boolean {
        synchronized(lock) {
            if (hasActiveSession) return false

            // 清理 1 小时前因异常中断遗留的临时语音缓存
            runCatching {
                val cutoff = System.currentTimeMillis() - 60 * 60_000L
                context.cacheDir.listFiles { f ->
                    f.name.startsWith("voice_capture_") && f.name.endsWith(".wav") && f.lastModified() < cutoff
                }?.forEach { it.delete() }
            }

            val sampleRate = 16_000
            val channelConfig = AudioFormat.CHANNEL_IN_MONO
            val audioFormat = AudioFormat.ENCODING_PCM_16BIT
            val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
            if (minBuf <= 0) return false
            val bufSize = (minBuf * 2).coerceAtLeast(4096)

            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    channelConfig,
                    audioFormat,
                    bufSize
                )
            }.getOrNull() ?: return false

            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { recorder.release() }
                return false
            }

            val out = ByteArrayOutputStream(sampleRate * 2 * 4)
            audioRecord = recorder
            pcmBuffer = out
            isCancelled.set(false)
            isRecording.set(true)
            hasActiveSession = true
            startMillis = System.currentTimeMillis()

            val maxBytes = sampleRate * 2 * 60 // 最长 60 秒保护
            runCatching { recorder.startRecording() }.onFailure {
                isRecording.set(false)
                hasActiveSession = false
                runCatching { recorder.release() }
                audioRecord = null
                pcmBuffer = null
                return false
            }

            val thread = Thread({
                val chunk = ByteArray(2048)
                while (isRecording.get()) {
                    val read = runCatching { recorder.read(chunk, 0, chunk.size) }.getOrDefault(-1)
                    if (read > 0) {
                        if (out.size() + read <= maxBytes) {
                            out.write(chunk, 0, read)
                        } else {
                            // 满 60 秒自动停止采集，但保留 hasActiveSession 与 pcmBuffer，待用户松手写出完整 WAV 并释放硬件
                            isRecording.set(false)
                            runCatching { recorder.stop() }
                            break
                        }
                        // 计算 16-bit PCM RMS 归一化音量并在主线程更新 UI 状态
                        var sumSq = 0.0
                        var i = 0
                        val samples = read / 2
                        while (i + 1 < read) {
                            val lo = chunk[i].toInt() and 0xFF
                            val hi = chunk[i + 1].toInt()
                            val sample = (hi shl 8) or lo
                            sumSq += sample.toDouble() * sample.toDouble()
                            i += 2
                        }
                        val rms = if (samples > 0) sqrt(sumSq / samples) else 0.0
                        val norm = ((rms - 280.0) / 5200.0).toFloat().coerceIn(0f, 1f)
                        mainHandler.post { onAmplitude(norm) }
                    } else if (read < 0) {
                        isRecording.set(false)
                        break
                    }
                }
            }, "TaskBrainVoiceRec")
            workerThread = thread
            thread.start()
            return true
        }
    }

    /** 在 IO 线程安全停止录音、释放硬件并写出 WAV 文件；若录音过短 (<450ms) 或已取消则返回 null */
    suspend fun stopAndBuildWav(): File? = withContext(Dispatchers.IO) {
        val recorder: AudioRecord?
        val thread: Thread?
        val buffer: ByteArrayOutputStream?
        val durationMs: Long
        val wasCancelled: Boolean

        synchronized(lock) {
            if (!hasActiveSession) return@withContext null
            hasActiveSession = false
            isRecording.set(false)
            durationMs = System.currentTimeMillis() - startMillis
            wasCancelled = isCancelled.get()
            recorder = audioRecord
            thread = workerThread
            buffer = pcmBuffer
            audioRecord = null
            workerThread = null
            pcmBuffer = null
        }

        // 先 stop() 唤醒阻塞中的 native read()，等待采集线程完全退出后再 release() 避免并发原生崩溃
        runCatching { recorder?.stop() }
        runCatching { thread?.join(1500L) }
        runCatching { recorder?.release() }

        val pcmBytes = buffer?.toByteArray()
        if (wasCancelled || pcmBytes == null || pcmBytes.size < 4096 || durationMs < 450L) {
            return@withContext null
        }

        val wavFile = File(context.cacheDir, "voice_capture_${System.currentTimeMillis()}.wav")
        runCatching {
            writeWavFile(wavFile, pcmBytes, sampleRate = 16_000, channels = 1, bitsPerSample = 16)
            wavFile
        }.getOrElse {
            runCatching { wavFile.delete() }
            null
        }
    }

    /** 取消录音并异步释放硬件（绝不阻塞主线程，且满 60s 后同样保证释放） */
    fun cancel() {
        val recorder: AudioRecord?
        val thread: Thread?
        synchronized(lock) {
            isCancelled.set(true)
            if (!hasActiveSession) return
            hasActiveSession = false
            isRecording.set(false)
            recorder = audioRecord
            thread = workerThread
            audioRecord = null
            workerThread = null
            pcmBuffer = null
        }
        Thread({
            runCatching { recorder?.stop() }
            runCatching { thread?.join(1500L) }
            runCatching { recorder?.release() }
        }, "TaskBrainVoiceCleanup").start()
    }

    private fun writeWavFile(
        target: File,
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ) {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        FileOutputStream(target).use { fos ->
            fos.write(header)
            fos.write(pcmData)
        }
    }
}

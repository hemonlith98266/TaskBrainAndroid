package com.hemon.taskbrain.util

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * 轻量原生 16kHz 16-bit 单声道 WAV 录音器（供底部输入胶囊「按住说话 → 松手调 API 转文字」使用）
 * - 实时输出归一化音量 0f..1f 驱动声波呼吸反馈
 * - 短于 450ms 自动丢弃防误触，最长 60s 安全上限
 */
class VoiceRecorder(private val context: Context) {

    private val isRecording = AtomicBoolean(false)
    private val isCancelled = AtomicBoolean(false)
    private var workerThread: Thread? = null
    private var audioRecord: AudioRecord? = null
    private var pcmBuffer: ByteArrayOutputStream? = null
    private var startMillis: Long = 0L

    @SuppressLint("MissingPermission")
    fun start(onAmplitude: (Float) -> Unit): Boolean {
        if (isRecording.get()) return false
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
        startMillis = System.currentTimeMillis()

        val maxBytes = sampleRate * 2 * 60 // 最长 60 秒保护
        runCatching { recorder.startRecording() }.onFailure {
            isRecording.set(false)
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
                        isRecording.set(false)
                        break
                    }
                    // 计算 16-bit PCM RMS 归一化音量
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
                    onAmplitude(norm)
                } else if (read < 0) {
                    break
                }
            }
        }, "TaskBrainVoiceRec")
        workerThread = thread
        thread.start()
        return true
    }

    /** 停止录音并写出 WAV 文件；若录音过短 (<450ms) 或已取消则返回 null */
    fun stopAndBuildWav(): File? {
        if (!isRecording.getAndSet(false)) return null
        val durationMs = System.currentTimeMillis() - startMillis
        val recorder = audioRecord
        audioRecord = null
        runCatching { recorder?.stop() }
        runCatching { workerThread?.join(600L) }
        workerThread = null
        runCatching { recorder?.release() }

        val pcmBytes = pcmBuffer?.toByteArray()
        pcmBuffer = null

        if (isCancelled.get() || pcmBytes == null || pcmBytes.size < 4096 || durationMs < 450L) {
            return null
        }

        val wavFile = File(context.cacheDir, "voice_capture_${System.currentTimeMillis()}.wav")
        return runCatching {
            writeWavFile(wavFile, pcmBytes, sampleRate = 16_000, channels = 1, bitsPerSample = 16)
            wavFile
        }.getOrElse {
            runCatching { wavFile.delete() }
            null
        }
    }

    /** 取消录音并释放硬件 */
    fun cancel() {
        isCancelled.set(true)
        if (isRecording.getAndSet(false)) {
            val recorder = audioRecord
            audioRecord = null
            runCatching { recorder?.stop() }
            runCatching { workerThread?.join(500L) }
            workerThread = null
            runCatching { recorder?.release() }
            pcmBuffer = null
        }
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

package com.hemon.taskbrain.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 本地图片压缩与拍照文件辅助工具
 * 统一将待发送图片等比缩放至长边 <= 1280px、JPEG 80% 质量并转为 Base64 Data URL。
 */
object ImageCompressor {

    private const val MAX_EDGE_PX = 1280
    private const val JPEG_QUALITY = 80

    /** 创建用于系统相机拍照的临时 FileProvider Uri，并自动清理 24 小时前遗留照片 */
    fun createCameraTempUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val cutoff = System.currentTimeMillis() - 24 * 60 * 60_000L
        runCatching {
            dir.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
        }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /** 将单个图片 Uri 压缩为 data:image/jpeg;base64,... 字符串 */
    suspend fun compressUriToDataUrl(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver

            // 1. 仅解码边界尺寸
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val srcWidth = boundsOptions.outWidth
            val srcHeight = boundsOptions.outHeight
            if (srcWidth <= 0 || srcHeight <= 0) return@runCatching null

            // 2. 计算合适的采样率，避免大图 OOM
            var sampleSize = 1
            val longest = max(srcWidth, srcHeight)
            while (longest / (sampleSize * 2) >= MAX_EDGE_PX) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            var bitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@runCatching null

            try {
                // 3. 校正 EXIF 旋转与镜像方向
                val exifMatrix = readExifMatrix(context, uri)
                if (exifMatrix != null) {
                    val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, exifMatrix, true)
                    if (transformed !== bitmap) {
                        bitmap.recycle()
                        bitmap = transformed
                    }
                }

                // 4. 精确等比缩放至长边 <= 1280px
                val curLongest = max(bitmap.width, bitmap.height)
                if (curLongest > MAX_EDGE_PX) {
                    val scale = MAX_EDGE_PX.toFloat() / curLongest.toFloat()
                    val dstW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
                    val dstH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
                    val scaled = Bitmap.createScaledBitmap(bitmap, dstW, dstH, true)
                    if (scaled !== bitmap) {
                        bitmap.recycle()
                        bitmap = scaled
                    }
                }

                // 5. JPEG 80% 压缩并 Base64 编码
                val baos = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos)

                val base64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                "data:image/jpeg;base64,$base64"
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }.getOrNull()
    }

    private fun readExifMatrix(context: Context, uri: Uri): Matrix? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> Matrix().apply { postRotate(90f) }
                    ExifInterface.ORIENTATION_ROTATE_180 -> Matrix().apply { postRotate(180f) }
                    ExifInterface.ORIENTATION_ROTATE_270 -> Matrix().apply { postRotate(270f) }
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> Matrix().apply { postScale(-1f, 1f) }
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> Matrix().apply { postScale(1f, -1f) }
                    ExifInterface.ORIENTATION_TRANSPOSE -> Matrix().apply { postRotate(90f); postScale(-1f, 1f) }
                    ExifInterface.ORIENTATION_TRANSVERSE -> Matrix().apply { postRotate(270f); postScale(-1f, 1f) }
                    else -> null
                }
            }
        }.getOrNull()
    }
}

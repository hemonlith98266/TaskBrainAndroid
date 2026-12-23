package com.hemon.taskbrain.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.hemon.taskbrain.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/** GitHub Release 版本检查结果 */
data class AppUpdateInfo(
    val tagName: String,
    val versionName: String,
    val remoteVersionCode: Int,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val htmlUrl: String,
    val hasUpdate: Boolean
)

/**
 * GitHub 仓库版本检测与本机 APK 下载安装管理器
 * - 通过 GitHub Releases API 检测最新版本
 * - 支持直连 + 镜像加速双通道下载，带实时进度回调
 * - 通过 FileProvider 调起系统安装器完成本机原地升级
 */
object AppUpdateManager {

    private const val REPO_OWNER = "hemonlith98266"
    private const val REPO_NAME = "TaskBrainAndroid"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val MIRROR_PREFIX = "https://ghfast.top/"

    private val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /** 检测 GitHub 最新 Release 版本 */
    suspend fun checkLatestRelease(): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "DingDongJi/${BuildConfig.VERSION_NAME}")
                .build()

            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    throw IllegalStateException("仓库尚未发布 Release 版本，请等待本次云端构建完成")
                }
                if (!resp.isSuccessful) {
                    throw IllegalStateException("检查更新失败（HTTP ${resp.code}）")
                }
                val bodyStr = resp.body?.string().orEmpty()
                val obj = json.parseToJsonElement(bodyStr).jsonObject
                val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val versionName = tag.removePrefix("v").ifBlank { "未知版本" }
                val notes = obj["body"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val htmlUrl = obj["html_url"]?.jsonPrimitive?.contentOrNull
                    ?: "https://github.com/$REPO_OWNER/$REPO_NAME/releases"

                val assets = obj["assets"]?.jsonArray.orEmpty()
                val apkAsset = assets.firstOrNull { el ->
                    val name = el.jsonObject["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    name.endsWith(".apk", ignoreCase = true)
                }?.jsonObject
                val apkUrl = apkAsset?.get("browser_download_url")?.jsonPrimitive?.contentOrNull.orEmpty()

                val remoteCode = parseRemoteVersionCode(versionName, notes)
                val hasUpdate = if (remoteCode > 0) {
                    remoteCode > BuildConfig.VERSION_CODE
                } else {
                    versionName != BuildConfig.VERSION_NAME && apkUrl.isNotBlank()
                }

                AppUpdateInfo(
                    tagName = tag.ifBlank { "v$versionName" },
                    versionName = versionName,
                    remoteVersionCode = remoteCode,
                    releaseNotes = notes,
                    apkDownloadUrl = apkUrl,
                    htmlUrl = htmlUrl,
                    hasUpdate = hasUpdate
                )
            }
        }
    }

    /** 流式下载 APK 到私有缓存目录（直连失败自动切加速镜像） */
    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (downloadUrl.isBlank()) throw IllegalStateException("该版本未附带 APK 安装包")
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(dir, "dingdongji_update.apk")
            if (target.exists()) target.delete()

            val candidates = listOf(downloadUrl, MIRROR_PREFIX + downloadUrl)
            var lastError: Throwable? = null
            for (url in candidates) {
                val ok = runCatching {
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", "DingDongJi/${BuildConfig.VERSION_NAME}")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                        val body = resp.body ?: throw IllegalStateException("空响应体")
                        val total = body.contentLength()
                        var downloaded = 0L
                        body.byteStream().use { input ->
                            FileOutputStream(target).use { output ->
                                val buf = ByteArray(16 * 1024)
                                var read = input.read(buf)
                                while (read >= 0) {
                                    output.write(buf, 0, read)
                                    downloaded += read
                                    if (total > 0) {
                                        onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                                    }
                                    read = input.read(buf)
                                }
                            }
                        }
                    }
                    if (!target.exists() || target.length() < 100_000L) {
                        throw IllegalStateException("下载的安装包不完整")
                    }
                }.onFailure { lastError = it }.isSuccess
                if (ok) {
                    onProgress(1f)
                    return@runCatching target
                }
            }
            throw (lastError ?: IllegalStateException("下载失败，请检查网络连接"))
        }
    }

    /** 调起系统安装器安装已下载的 APK；未开启未知来源权限时先跳转授权 */
    fun installApk(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(permIntent)
            return false
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
        return true
    }

    /** 从 Release 描述（build 123）或版本号（2.0.23 -> 123）推断远端 versionCode */
    private fun parseRemoteVersionCode(versionName: String, notes: String): Int {
        val byNotes = Regex("""build\s+(\d+)""", RegexOption.IGNORE_CASE).find(notes)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (byNotes != null && byNotes > 0) return byNotes
        val parts = versionName.split(".")
        val patch = parts.getOrNull(2)?.toIntOrNull()
        return if (patch != null && patch > 0) 100 + patch else 0
    }
}

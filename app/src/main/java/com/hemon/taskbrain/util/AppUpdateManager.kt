package com.hemon.taskbrain.util

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.hemon.taskbrain.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/** GitHub Release 版本检查结果 */
data class AppUpdateInfo(
    val tagName: String,
    val versionName: String,
    val remoteVersionCode: Int,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkApiAssetUrl: String = "",
    val htmlUrl: String,
    val hasUpdate: Boolean
)

/**
 * GitHub 仓库版本检测与本机 APK 下载安装管理器
 * - 兼容公开仓库（零配置）与私有仓库（本机配置只读 GitHub Token）
 * - 公开仓库支持直连 + 加速镜像双通道；私有仓库采用 Asset API 302 预签名流式下载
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

    private val noRedirectClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()

    /** 检测 GitHub 最新 Release 版本（私有仓库需传 githubToken；Token 失效时自动回退公开仓匿名查询） */
    suspend fun checkLatestRelease(githubToken: String = ""): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val token = githubToken.trim()
            fun buildRequest(useToken: String): Request {
                val rb = Request.Builder()
                    .url(LATEST_RELEASE_API)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "DingDongJi/${BuildConfig.VERSION_NAME}")
                if (useToken.isNotEmpty()) {
                    rb.header("Authorization", "Bearer $useToken")
                }
                return rb.build()
            }

            var resp = client.newCall(buildRequest(token)).execute()
            if (token.isNotEmpty() && (resp.code == 401 || resp.code == 403)) {
                resp.close()
                resp = client.newCall(buildRequest("")).execute()
            }

            resp.use { r ->
                if (r.code == 403 || r.code == 429) {
                    val remaining = r.header("X-RateLimit-Remaining")
                    val msg = if (remaining == "0") {
                        "GitHub 公开接口请求过于频繁（匿名限流 HTTP ${r.code}），请稍后再试"
                    } else {
                        "GitHub 访问受限（HTTP ${r.code}），请稍后重试或检查网络"
                    }
                    throw IllegalStateException(msg)
                }
                if (r.code == 404) {
                    throw IllegalStateException("未找到 Release（404）：请确认 Releases 中已有发布版本")
                }
                if (r.code == 401) {
                    throw IllegalStateException("GitHub 鉴权失败（HTTP 401），已自动尝试匿名查询仍未成功")
                }
                if (!r.isSuccessful) {
                    throw IllegalStateException("检查更新失败（HTTP ${r.code}）")
                }
                val bodyStr = r.body?.string().orEmpty()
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
                val apkApiUrl = apkAsset?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()

                val remoteCode = parseRemoteVersionCode(versionName, notes)
                val hasUpdate = if (remoteCode > 0) {
                    remoteCode > BuildConfig.VERSION_CODE
                } else {
                    versionName != BuildConfig.VERSION_NAME && (apkUrl.isNotBlank() || apkApiUrl.isNotBlank())
                }

                AppUpdateInfo(
                    tagName = tag.ifBlank { "v$versionName" },
                    versionName = versionName,
                    remoteVersionCode = remoteCode,
                    releaseNotes = notes,
                    apkDownloadUrl = apkUrl,
                    apkApiAssetUrl = apkApiUrl,
                    htmlUrl = htmlUrl,
                    hasUpdate = hasUpdate
                )
            }
        }
    }

    /** 流式下载 APK 到私有缓存目录（私有仓库走 Asset API 预签名直链，公开仓库支持镜像兜底） */
    suspend fun downloadApk(
        context: Context,
        info: AppUpdateInfo,
        githubToken: String = "",
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val token = githubToken.trim()
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(dir, "dingdongji_update.apk")
            if (target.exists()) target.delete()

            // 私有仓库：先通过 Asset API 获取不带鉴权的 S3 预签名临时下载 URL
            val candidates = mutableListOf<String>()
            if (token.isNotEmpty() && info.apkApiAssetUrl.isNotBlank()) {
                val signedUrl = resolvePrivateAssetSignedUrl(info.apkApiAssetUrl, token)
                if (!signedUrl.isNullOrBlank()) {
                    candidates.add(signedUrl)
                }
            }
            if (info.apkDownloadUrl.isNotBlank()) {
                candidates.add(info.apkDownloadUrl)
                if (token.isEmpty()) {
                    candidates.add(MIRROR_PREFIX + info.apkDownloadUrl)
                }
            }
            if (candidates.isEmpty()) throw IllegalStateException("该版本未附带 APK 安装包")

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

    private fun resolvePrivateAssetSignedUrl(assetApiUrl: String, token: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(assetApiUrl)
                .header("Accept", "application/octet-stream")
                .header("Authorization", "Bearer $token")
                .header("User-Agent", "DingDongJi/${BuildConfig.VERSION_NAME}")
                .build()
            noRedirectClient.newCall(req).execute().use { resp ->
                if (resp.code in 300..399) resp.header("Location") else null
            }
        }.getOrNull()
    }

    const val EXTRA_APK_PATH = "extra_apk_path"

    private val _pendingConfirmIntent = MutableSharedFlow<Intent>(extraBufferCapacity = 1)
    val pendingConfirmIntent: SharedFlow<Intent> = _pendingConfirmIntent.asSharedFlow()

    /** 优先交由前台 MainActivity 拉起 PackageInstaller 确认弹窗，避免 Android 14/15 后台拉起拦截导致转圈 */
    fun dispatchInstallConfirmIntent(context: Context, confirmIntent: Intent) {
        if (_pendingConfirmIntent.subscriptionCount.value > 0 && _pendingConfirmIntent.tryEmit(confirmIntent)) {
            return
        }
        confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(confirmIntent) }
    }

    /** 在外部浏览器打开 GitHub Release 页面作为最终兜底 */
    fun openReleaseInBrowser(context: Context, url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /** 使用系统标准 ACTION_VIEW 调起安装包（作为 PackageInstaller 受限时的兜底方案） */
    fun launchFallbackInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        return runCatching {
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
            true
        }.getOrDefault(false)
    }

    /**
     * 使用 Android 官方 PackageInstaller.Session 发起轻量原生更新；
     * 使用 USER_ACTION_REQUIRED 避免国产 ROM 拒绝静默自更新；失败时自动回退至 ACTION_VIEW。
     */
    suspend fun installApk(context: Context, apkFile: File): Boolean = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(permIntent)
            }
            return@withContext false
        }

        val sessionOk = runCatching {
            val installer = context.packageManager.packageInstaller
            // 清理此前失败或挂起的残留 Session，防止国产 ROM 锁死校验队列
            runCatching {
                installer.mySessions.forEach { info ->
                    runCatching { installer.abandonSession(info.sessionId) }
                }
            }
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(apkFile.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                }
            }
            val sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                session.openWrite("dingdongji_update.apk", 0L, apkFile.length()).use { out ->
                    FileInputStream(apkFile).use { input ->
                        input.copyTo(out)
                    }
                    session.fsync(out)
                }
                val callbackIntent = Intent(context, UpdateInstallReceiver::class.java).apply {
                    putExtra(EXTRA_APK_PATH, apkFile.absolutePath)
                }
                val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
                val pendingIntent = PendingIntent.getBroadcast(context, sessionId, callbackIntent, flags)
                session.commit(pendingIntent.intentSender)
            }
            true
        }.getOrDefault(false)

        if (!sessionOk) {
            withContext(Dispatchers.Main) {
                launchFallbackInstaller(context, apkFile)
            }
        }
        true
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

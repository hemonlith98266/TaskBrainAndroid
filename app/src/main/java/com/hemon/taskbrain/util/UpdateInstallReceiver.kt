package com.hemon.taskbrain.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.widget.Toast
import androidx.core.content.IntentCompat
import java.io.File

/**
 * 接收 Android PackageInstaller Session 安装回调：
 * - STATUS_PENDING_USER_ACTION：拉起系统原生轻量确认更新弹窗（脱离老式全屏转圈安装器）
 * - STATUS_FAILURE*：给出清晰失败原因 Toast
 */
class UpdateInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                if (confirmIntent != null) {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(confirmIntent) }
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                Toast.makeText(context, "叮咚记更新完成", Toast.LENGTH_SHORT).show()
            }
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                // 用户主动取消安装，无需报错
            }
            PackageInstaller.STATUS_FAILURE_CONFLICT -> {
                Toast.makeText(
                    context,
                    "签名冲突无法覆盖安装：请先在设置里导出备份，卸载旧版后再安装",
                    Toast.LENGTH_LONG
                ).show()
            }
            else -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                val apkPath = intent.getStringExtra(AppUpdateManager.EXTRA_APK_PATH).orEmpty()
                val isSignatureError = msg.contains("INCOMPATIBLE", ignoreCase = true) ||
                    msg.contains("SIGNATURE", ignoreCase = true)
                if (isSignatureError) {
                    Toast.makeText(
                        context,
                        "签名不一致无法覆盖安装：请先在设置里导出备份，卸载旧版后再安装",
                        Toast.LENGTH_LONG
                    ).show()
                } else if (apkPath.isNotBlank() && AppUpdateManager.launchFallbackInstaller(context, File(apkPath))) {
                    // 国产 ROM 限制 PackageInstaller 时自动无缝切回标准安装器
                } else {
                    Toast.makeText(
                        context,
                        if (msg.isNotBlank()) "安装未完成：$msg" else "安装未完成，请重试",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
}

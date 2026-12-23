package com.jobmate.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.jobmate.app.JobMateApp
import com.jobmate.app.core.cleanTipText
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun rememberApp(): JobMateApp = LocalContext.current.applicationContext as JobMateApp

/** 应用内纯文字提示：不使用系统 Toast，因此不会附带任何图片/表情图标。 */
object ToastBus {
    data class ToastMessage(val id: Long, val text: String)

    val messages = MutableStateFlow<ToastMessage?>(null)

    fun show(text: String) {
        messages.value = ToastMessage(System.nanoTime(), text)
    }
}

fun Context.toast(message: String) {
    val text = cleanTipText(message)
    if (text.isNotBlank()) ToastBus.show(text)
}

fun Context.openSystemSettings(action: String): Boolean =
    runCatching {
        startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

fun Context.launchPackage(packageName: String): Boolean {
    val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching { startActivity(intent) }.isSuccess
}

fun Context.openUrl(url: String): Boolean =
    runCatching {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

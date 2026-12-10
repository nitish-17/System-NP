package com.np.process.ui.common

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent

internal fun copyPlainTextToClipboard(
    context: Context,
    label: String,
    text: String,
): Boolean {
    val manager = context.getSystemService(ClipboardManager::class.java) ?: return false
    manager.setPrimaryClip(ClipData.newPlainText(label, text))
    return true
}

internal fun sharePlainText(
    context: Context,
    subject: String,
    chooserTitle: String,
    text: String,
): Boolean {
    val sendIntent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
    return try {
        context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

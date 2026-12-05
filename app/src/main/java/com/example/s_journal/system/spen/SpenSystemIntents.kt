package com.example.s_journal.system.spen

import android.content.Context
import android.content.Intent
import android.provider.Settings

object SpenSystemIntents {
    private const val ACTION_SAMSUNG_SPEN_SETTINGS = "com.samsung.settings.SPEN_SETTINGS"

    /**
     * Launches Samsung One UI's native S Pen & Air Command settings panel directly on Galaxy devices,
     * falling back safely to Android system Settings on non-Samsung builds/emulators.
     */
    fun openSamsungSpenSettings(context: Context) {
        val spenIntent = Intent(ACTION_SAMSUNG_SPEN_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            if (spenIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(spenIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (!launched) {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }
}

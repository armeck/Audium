package com.example.playback

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import java.util.Locale

/**
 * Opens Android's native audio output switcher (Bluetooth headphones/speakers,
 * phone speaker, USB audio, etc.), falling back gracefully if unavailable.
 */
fun openSystemOutputSwitcher(context: Context) {
    val candidates = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            add(
                Intent("com.android.settings.panel.action.MEDIA_OUTPUT").apply {
                    putExtra("com.android.settings.panel.extra.PACKAGE_NAME", context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(
                Intent(Settings.Panel.ACTION_VOLUME).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
        add(
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }

    for (intent in candidates) {
        if (runCatching { context.startActivity(intent) }.isSuccess) {
            return
        }
    }
}

/**
 * Infers a Chromecast-compatible audio MIME type from a remote episode URL.
 */
fun inferAudioMimeType(audioUrl: String): String {
    val clean = audioUrl.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
    return when {
        clean.endsWith(".m4a") || clean.endsWith(".mp4") -> "audio/mp4"
        clean.endsWith(".aac") -> "audio/aac"
        clean.endsWith(".ogg") || clean.endsWith(".oga") || clean.endsWith(".opus") -> "audio/ogg"
        clean.endsWith(".wav") -> "audio/wav"
        clean.endsWith(".flac") -> "audio/flac"
        else -> "audio/mpeg"
    }
}

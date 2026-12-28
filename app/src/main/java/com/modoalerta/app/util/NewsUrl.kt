package com.modoalerta.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URI

object NewsUrl {
    val ALLOWED_HOSTS: Set<String> = setOf(
        "www.abc.com.py",
        "www.lanacion.com.py",
        "www.npy.com.py",
        "www.latribuna.com.py",
        "www.hoy.com.py",
    )

    fun isSafeNewsUrl(url: String?): Boolean {
        if (url == null || url.isEmpty() || url.length > 2048 || url != url.trim()) return false
        return runCatching {
            val uri = URI(url)
            uri.scheme.equals("https", ignoreCase = true) &&
                uri.userInfo == null &&
                uri.host?.lowercase() in ALLOWED_HOSTS &&
                (uri.port == -1 || uri.port == 443)
        }.getOrDefault(false)
    }

    fun openNewsUrl(context: Context, url: String?): Boolean {
        if (!isSafeNewsUrl(url)) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}

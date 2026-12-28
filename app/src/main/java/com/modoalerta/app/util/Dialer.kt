package com.modoalerta.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URI

object Dialer {
    private val SAFE_DIAL = Regex("^[0-9+*#]{2,20}$")

    fun isSafeDial(number: String?): Boolean =
        number != null && SAFE_DIAL.matches(number)

    /** Opens the dialer with the number pre-filled. Never places the call automatically. */
    fun dial(context: Context, number: String?): Boolean {
        if (!isSafeDial(number)) return false
        return try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${number!!.trim()}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Builds an official wa.me link only for plain international digits. */
    fun whatsAppUrl(dial: String?): String? {
        if (dial == null || !Regex("^[0-9]{8,15}$").matches(dial)) return null
        return "https://wa.me/$dial"
    }
}

object ExternalLinks {
    fun isSafeHttpsUrl(url: String?): Boolean {
        if (url == null || url.isEmpty() || url.length > 2048 || url != url.trim()) return false
        return runCatching {
            val uri = URI(url)
            uri.scheme.equals("https", ignoreCase = true) &&
                uri.userInfo == null &&
                !uri.host.isNullOrBlank() &&
                (uri.port == -1 || uri.port == 443)
        }.getOrDefault(false)
    }

    fun openHttps(context: Context, url: String?): Boolean {
        if (!isSafeHttpsUrl(url)) return false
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

package com.modoalerta.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.modoalerta.app.util.NewsUrl
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class NewsUrlTest {
    @Test
    fun `allows only https urls from allowlisted hosts`() {
        assertTrue(NewsUrl.isSafeNewsUrl("https://www.abc.com.py/nota"))
        assertTrue(NewsUrl.isSafeNewsUrl("https://www.lanacion.com.py/nota"))
        assertTrue(NewsUrl.isSafeNewsUrl("https://www.npy.com.py/nota"))
        assertTrue(NewsUrl.isSafeNewsUrl("https://www.latribuna.com.py/nota"))
        assertTrue(NewsUrl.isSafeNewsUrl("https://www.hoy.com.py/nacionales/2026/12/28/nota"))
    }

    @Test
    fun `rejects unsafe schemes hosts userinfo ports and long urls`() {
        assertFalse(NewsUrl.isSafeNewsUrl(null))
        assertFalse(NewsUrl.isSafeNewsUrl(""))
        assertFalse(NewsUrl.isSafeNewsUrl("http://www.abc.com.py/nota"))
        assertFalse(NewsUrl.isSafeNewsUrl("javascript:alert(1)"))
        assertFalse(NewsUrl.isSafeNewsUrl("file:///etc/passwd"))
        assertFalse(NewsUrl.isSafeNewsUrl("data:text/html,hola"))
        assertFalse(NewsUrl.isSafeNewsUrl("https://evil.example.com/nota"))
        assertFalse(NewsUrl.isSafeNewsUrl("https://user@www.abc.com.py/nota"))
        assertFalse(NewsUrl.isSafeNewsUrl("https://www.abc.com.py:8443/nota"))
        assertFalse(NewsUrl.isSafeNewsUrl("https://www.abc.com.py/" + "a".repeat(2100)))
        assertFalse(NewsUrl.isSafeNewsUrl(" https://www.abc.com.py/nota"))
    }

    @Test
    fun `openNewsUrl rejects unsafe urls without launching`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(NewsUrl.openNewsUrl(context, "javascript:alert(1)"))
        assertFalse(NewsUrl.openNewsUrl(context, "http://www.abc.com.py/nota"))
        assertFalse(NewsUrl.openNewsUrl(context, null))
    }
}

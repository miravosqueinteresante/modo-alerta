package com.modoalerta.app

import com.modoalerta.app.util.Dialer
import com.modoalerta.app.util.ExternalLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DialerTest {
    @Test
    fun `accepts short emergency codes and sanitized phone dial strings`() {
        assertTrue(Dialer.isSafeDial("911"))
        assertTrue(Dialer.isSafeDial("132"))
        assertTrue(Dialer.isSafeDial("141"))
        assertTrue(Dialer.isSafeDial("+595981778178"))
        assertTrue(Dialer.isSafeDial("595975635041"))
        assertFalse(Dialer.isSafeDial(null))
        assertFalse(Dialer.isSafeDial(""))
        assertFalse(Dialer.isSafeDial("911; rm"))
        assertFalse(Dialer.isSafeDial("tel:911"))
        assertFalse(Dialer.isSafeDial("1"))
    }

    @Test
    fun `builds whatsapp link only for plain international digits`() {
        assertEquals("https://wa.me/595975635041", Dialer.whatsAppUrl("595975635041"))
        assertNull(Dialer.whatsAppUrl("+595975635041"))
        assertNull(Dialer.whatsAppUrl("911"))
        assertNull(Dialer.whatsAppUrl("https://evil.example"))
        assertNull(Dialer.whatsAppUrl(null))
    }

    @Test
    fun `external links only accept https without userinfo or custom ports`() {
        assertTrue(ExternalLinks.isSafeHttpsUrl("https://www.meteorologia.gov.py/avisos"))
        assertTrue(ExternalLinks.isSafeHttpsUrl("https://maps.app.goo.gl/abc"))
        assertFalse(ExternalLinks.isSafeHttpsUrl("http://www.meteorologia.gov.py/avisos"))
        assertFalse(ExternalLinks.isSafeHttpsUrl("javascript:alert(1)"))
        assertFalse(ExternalLinks.isSafeHttpsUrl("https://user:pass@example.com/"))
        assertFalse(ExternalLinks.isSafeHttpsUrl("https://example.com:8443/"))
        assertFalse(ExternalLinks.isSafeHttpsUrl(" https://example.com/"))
        assertFalse(ExternalLinks.isSafeHttpsUrl(null))
    }
}

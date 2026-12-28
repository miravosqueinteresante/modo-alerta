import { describe, expect, it } from 'vitest'
import {
  NEWS_ALLOWED_HOSTS,
  isSafeDial,
  isSafeHttpsUrl,
  isSafeNewsUrl,
  telHref,
  whatsAppUrl,
} from './urls'

describe('URLs seguras', () => {
  it('accepts only allowlisted HTTPS news hosts', () => {
    expect([...NEWS_ALLOWED_HOSTS].sort()).toEqual([
      'www.abc.com.py',
      'www.hoy.com.py',
      'www.lanacion.com.py',
      'www.latribuna.com.py',
      'www.npy.com.py',
    ])
    expect(isSafeNewsUrl('https://www.abc.com.py/1')).toBe(true)
    expect(isSafeNewsUrl('https://www.hoy.com.py/')).toBe(true)
    for (const bad of [
      'http://www.abc.com.py/1',
      'https://evil.com/x',
      'https://user@www.abc.com.py/x',
      'https://www.abc.com.py:8443/x',
      'javascript:alert(1)',
      ' https://www.abc.com.py/1',
      'x'.repeat(2049),
      null,
      '',
    ]) {
      expect(isSafeNewsUrl(bad)).toBe(false)
    }
  })

  it('validates generic HTTPS URLs without credentials or non-default ports', () => {
    expect(isSafeHttpsUrl('https://wa.me/595975635041')).toBe(true)
    expect(isSafeHttpsUrl('https://www.meteorologia.gov.py/avisos')).toBe(true)
    expect(isSafeHttpsUrl('http://x.com')).toBe(false)
    expect(isSafeHttpsUrl('https://x.com:444/a')).toBe(false)
    expect(isSafeHttpsUrl('https://u:p@x.com/a')).toBe(false)
    expect(isSafeHttpsUrl('javascript:alert(1)')).toBe(false)
    expect(isSafeHttpsUrl(null)).toBe(false)
  })

  it('builds tel and WhatsApp links only from safe numbers', () => {
    expect(isSafeDial('0213269566')).toBe(true)
    expect(isSafeDial('*140')).toBe(true)
    expect(isSafeDial('javascript:alert(1)')).toBe(false)
    expect(isSafeDial('1')).toBe(false)
    expect(telHref('0213269566')).toBe('tel:0213269566')
    expect(telHref('abc')).toBeNull()
    expect(whatsAppUrl('595975635041')).toBe('https://wa.me/595975635041')
    expect(whatsAppUrl('123')).toBeNull()
    expect(whatsAppUrl('595975635041x')).toBeNull()
  })
})

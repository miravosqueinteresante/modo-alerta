export const NEWS_ALLOWED_HOSTS: ReadonlySet<string> = new Set([
  'www.abc.com.py',
  'www.lanacion.com.py',
  'www.npy.com.py',
  'www.latribuna.com.py',
  'www.hoy.com.py',
])

function withinLimit(raw: string): boolean {
  return raw.length > 0 && raw.length <= 2048 && raw === raw.trim()
}

export function isSafeHttpsUrl(raw: string | null | undefined): boolean {
  if (typeof raw !== 'string' || !withinLimit(raw)) return false
  try {
    const url = new URL(raw)
    return (
      url.protocol === 'https:' &&
      url.username === '' &&
      url.password === '' &&
      url.hostname.length > 0 &&
      (url.port === '' || url.port === '443')
    )
  } catch {
    return false
  }
}

export function isSafeNewsUrl(raw: string | null | undefined): boolean {
  if (!isSafeHttpsUrl(raw) || raw == null) return false
  try {
    return NEWS_ALLOWED_HOSTS.has(new URL(raw).hostname.toLowerCase())
  } catch {
    return false
  }
}

const SAFE_DIAL = /^[0-9+*#]{2,20}$/

export function isSafeDial(number: string | null | undefined): boolean {
  return typeof number === 'string' && SAFE_DIAL.test(number)
}

export function telHref(dial: string | null | undefined): string | null {
  if (!isSafeDial(dial) || dial == null) return null
  return `tel:${dial.trim()}`
}

export function whatsAppUrl(dial: string | null | undefined): string | null {
  if (typeof dial !== 'string' || !/^[0-9]{8,15}$/.test(dial)) return null
  return `https://wa.me/${dial}`
}

import type {
  ForecastInfo,
  HourlyWeather,
  RainBasin,
  RiverStatus,
  ShelterItem,
  SheltersInfo,
  WeatherCondition,
  WeatherInfo,
} from './types'

const TZ = 'America/Asuncion'
const DATE_RE = /^(\d{4})-(\d{2})-(\d{2})$/

function parseLocalDateParts(value: string | null | undefined): [number, number, number] | null {
  if (!value) return null
  const match = DATE_RE.exec(value)
  if (!match) return null
  const year = Number(match[1])
  const month = Number(match[2])
  const day = Number(match[3])
  if (month < 1 || month > 12 || day < 1 || day > 31) return null
  const date = new Date(Date.UTC(year, month - 1, day))
  if (
    date.getUTCFullYear() !== year ||
    date.getUTCMonth() !== month - 1 ||
    date.getUTCDate() !== day
  ) {
    return null
  }
  return [year, month, day]
}

function pad2(value: number): string {
  return String(value).padStart(2, '0')
}

function parseOffsetMillis(iso: string | null | undefined): number | null {
  if (!iso) return null
  const millis = Date.parse(iso)
  return Number.isNaN(millis) ? null : millis
}

function zonedParts(millis: number): Record<'day' | 'month' | 'year' | 'hour' | 'minute', string> {
  const parts = new Intl.DateTimeFormat('en-US', {
    timeZone: TZ,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  }).formatToParts(new Date(millis))
  const result: Record<string, string> = {}
  for (const part of parts) {
    if (part.type !== 'literal') result[part.type] = part.value
  }
  return result as Record<'day' | 'month' | 'year' | 'hour' | 'minute', string>
}

function localDateInAsuncion(millis: number): string {
  const p = zonedParts(millis)
  return `${p.year}-${p.month}-${p.day}`
}

function decimals(value: number, digits: number): string {
  return value.toFixed(digits).replace('.', ',')
}

export function formatLevel(levelM: number | null | undefined): string {
  if (levelM == null || !Number.isFinite(levelM)) return 'Sin dato'
  return `${decimals(levelM, 2)} m`
}

export function formatTrend(trendCm: number | null | undefined): string {
  if (trendCm == null || !Number.isFinite(trendCm)) return 'Sin dato'
  const rounded = Math.round(trendCm)
  if (rounded > 0) return `+${rounded} cm`
  if (rounded < 0) return `${rounded} cm`
  return '0 cm'
}

export function trendArrow(trendCm: number | null | undefined): string {
  if (trendCm == null || !Number.isFinite(trendCm) || trendCm === 0) return '→'
  return trendCm > 0 ? '↑' : '↓'
}

export function statusLabel(status: string | null | undefined): string {
  switch (status) {
    case 'normal':
      return 'Normal'
    case 'alerta':
      return 'Alerta'
    case 'critico':
      return 'Crítico'
    case 'desastre':
      return 'Desastre'
    default:
      return 'Sin dato'
  }
}

export function conditionLabel(condition: string | null | undefined): string {
  switch (condition) {
    case 'clear':
      return 'Despejado'
    case 'cloudy':
      return 'Nublado'
    case 'rain':
      return 'Lluvia'
    case 'storm':
      return 'Tormenta'
    default:
      return 'Sin dato'
  }
}

export function weatherCodeLabel(weatherCode: number | null | undefined): string | null {
  if (weatherCode == null || !Number.isFinite(weatherCode)) return null
  switch (Math.trunc(weatherCode)) {
    case 0:
      return 'Despejado'
    case 1:
      return 'Mayormente despejado'
    case 2:
      return 'Parcialmente nublado'
    case 3:
      return 'Cubierto'
    case 45:
    case 48:
      return 'Niebla'
    case 51:
    case 53:
    case 55:
      return 'Llovizna'
    case 56:
    case 57:
      return 'Llovizna helada'
    case 61:
      return 'Lluvia débil'
    case 63:
      return 'Lluvia'
    case 65:
      return 'Lluvia fuerte'
    case 66:
    case 67:
      return 'Lluvia helada'
    case 71:
    case 73:
    case 75:
    case 77:
      return 'Nieve'
    case 80:
      return 'Chaparrones débiles'
    case 81:
      return 'Chaparrones'
    case 82:
      return 'Chaparrones fuertes'
    case 85:
    case 86:
      return 'Chaparrones de nieve'
    case 95:
      return 'Tormenta'
    case 96:
    case 99:
      return 'Tormenta con granizo'
    default:
      return null
  }
}

export function weatherConditionLabel(weather: WeatherInfo | null | undefined): string {
  return weatherCodeLabel(weather?.weatherCode) ?? conditionLabel(weather?.condition)
}

export function rainNowLabel(weather: WeatherInfo | null | undefined): string | null {
  const mm = weather?.precipitationMm
  if (mm == null || !Number.isFinite(mm) || mm < 0) return null
  return mm > 0.05 ? `Lloviendo ahora · ${formatMm(mm)}` : 'Sin precipitación ahora'
}

export function formatPercent(value: number | null | undefined): string {
  if (value == null || !Number.isFinite(value)) return 'Sin dato'
  return `${Math.round(value)} %`
}

export function formatWind(value: number | null | undefined): string {
  if (value == null || !Number.isFinite(value)) return 'Sin dato'
  return `${decimals(value, 1)} km/h`
}

export function formatAge(ageMillis: number | null | undefined): string {
  if (ageMillis == null) return 'antigüedad desconocida'
  const millis = Math.max(0, ageMillis)
  if (millis < 60_000) return 'recién'
  const minutes = Math.floor(millis / 60_000)
  if (minutes < 60) return `hace ${minutes} min`
  if (minutes < 24 * 60) return `hace ${Math.floor(minutes / 60)} h`
  return `hace ${Math.floor(minutes / (24 * 60))} d`
}

export function formatRelativeTime(
  isoDateTime: string | null | undefined,
  nowMillis: number,
): string {
  const parsed = parseOffsetMillis(isoDateTime)
  if (parsed == null) return 'antigüedad desconocida'
  return formatAge(Math.max(0, nowMillis - parsed))
}

export function formatDate(isoDate: string | null | undefined): string {
  const parts = parseLocalDateParts(isoDate)
  if (!parts) return 'Sin dato'
  return `${pad2(parts[2])}/${pad2(parts[1])}`
}

export function formatDateFull(isoDate: string | null | undefined): string {
  const parts = parseLocalDateParts(isoDate)
  if (!parts) return 'Sin dato'
  return `${pad2(parts[2])}/${pad2(parts[1])}/${parts[0]}`
}

export function formatDateTime(isoDateTime: string | null | undefined): string {
  const parsed = parseOffsetMillis(isoDateTime)
  if (parsed == null) return 'Sin dato'
  const p = zonedParts(parsed)
  return `${p.day}/${p.month} ${p.hour}:${p.minute}`
}

export function formatMm(value: number | null | undefined): string {
  if (value == null || !Number.isFinite(value)) return 'Sin dato'
  const rounded = Math.round(value * 10) / 10
  const text = Number.isInteger(rounded) ? String(rounded) : decimals(rounded, 1)
  return `${text} mm`
}

export function formatTemp(value: number | null | undefined): string {
  if (value == null || !Number.isFinite(value)) return 'Sin dato'
  return `${decimals(value, 1)} °C`
}

export function isForecastExpired(
  weather: WeatherInfo | null | undefined,
  nowMillis: number,
): boolean {
  if (!weather) return true
  const validUntil = parseOffsetMillis(weather.validUntil)
  if (validUntil == null) return true
  return nowMillis > validUntil
}

function futureEntries(
  weather: WeatherInfo | null | undefined,
  nowMillis: number,
  hours: number,
  minEntries: number,
): HourlyWeather[] | null {
  if (!weather || isForecastExpired(weather, nowMillis)) return null
  const end = nowMillis + hours * 60 * 60 * 1000
  const entries: HourlyWeather[] = []
  for (const entry of weather.hourly) {
    const time = parseOffsetMillis(entry.time)
    if (time == null) continue
    if (time < nowMillis || time >= end) continue
    entries.push(entry)
  }
  return entries.length >= minEntries ? entries : null
}

function sumPrecipitation(entries: HourlyWeather[] | null): number | null {
  if (!entries) return null
  let total = 0
  for (const entry of entries) {
    const mm = entry.precipitationMm
    if (mm == null || !Number.isFinite(mm) || mm < 0) return null
    total += mm
  }
  return total
}

function maxProbability(entries: HourlyWeather[] | null): number | null {
  if (!entries) return null
  let max: number | null = null
  for (const entry of entries) {
    const value = entry.precipitationProbabilityPct
    if (value == null || !Number.isFinite(value) || value < 0 || value > 100) return null
    max = max == null ? value : Math.max(max, value)
  }
  return max
}

export function rainNext3h(weather: WeatherInfo | null | undefined, nowMillis: number): number | null {
  return sumPrecipitation(futureEntries(weather, nowMillis, 3, 1))
}

export function rainNext24h(weather: WeatherInfo | null | undefined, nowMillis: number): number | null {
  return sumPrecipitation(futureEntries(weather, nowMillis, 24, 12))
}

export function rainProbabilityNext3h(
  weather: WeatherInfo | null | undefined,
  nowMillis: number,
): number | null {
  return maxProbability(futureEntries(weather, nowMillis, 3, 1))
}

export function rainProbabilityNext24h(
  weather: WeatherInfo | null | undefined,
  nowMillis: number,
): number | null {
  return maxProbability(futureEntries(weather, nowMillis, 24, 12))
}

export function tempMax24h(
  weather: WeatherInfo | null | undefined,
  nowMillis: number,
): number | null {
  return temperatureExtreme(weather, nowMillis, true)
}

export function tempMin24h(
  weather: WeatherInfo | null | undefined,
  nowMillis: number,
): number | null {
  return temperatureExtreme(weather, nowMillis, false)
}

function temperatureExtreme(
  weather: WeatherInfo | null | undefined,
  nowMillis: number,
  maximum: boolean,
): number | null {
  const entries = futureEntries(weather, nowMillis, 24, 12)
  if (!entries) return null
  let result: number | null = null
  for (const entry of entries) {
    const value = entry.temperatureC
    if (value == null || !Number.isFinite(value)) return null
    result = result == null ? value : maximum ? Math.max(result, value) : Math.min(result, value)
  }
  return result
}

export function thresholdRelation(
  levelM: number | null | undefined,
  thresholdM: number | null | undefined,
): string {
  if (
    levelM == null ||
    thresholdM == null ||
    !Number.isFinite(levelM) ||
    !Number.isFinite(thresholdM)
  ) {
    return 'Sin dato'
  }
  const diff = levelM - thresholdM
  if (Math.abs(diff) < 0.005) return 'en el umbral'
  const delta = `${decimals(Math.abs(diff), 2)} m`
  return diff > 0 ? `${delta} sobre` : `faltan ${delta}`
}

export function formatMeterRange(
  minM: number | null | undefined,
  maxM: number | null | undefined,
): string {
  if (
    minM == null ||
    maxM == null ||
    !Number.isFinite(minM) ||
    !Number.isFinite(maxM)
  ) {
    return 'Sin dato'
  }
  if (Math.abs(minM - maxM) < 0.0001) return `${decimals(minM, 2)} m`
  return `${decimals(minM, 2)}–${decimals(maxM, 2)} m`
}

export function formatPeakWindow(
  desde: string | null | undefined,
  hasta: string | null | undefined,
): string | null {
  const start = parseLocalDateParts(desde)
  const end = parseLocalDateParts(hasta)
  if (!start && !end) return null
  const fmt = (parts: [number, number, number]) => `${pad2(parts[2])}/${pad2(parts[1])}`
  if (start && end) {
    return start.join('-') === end.join('-') ? fmt(start) : `${fmt(start)}–${fmt(end)}`
  }
  return start ? fmt(start) : fmt(end!)
}

export function formatUncertainty(value: number | null | undefined): string | null {
  if (value == null || !Number.isFinite(value)) return null
  return `±${decimals(value, 2)} m`
}

export function formatCount(value: number | null | undefined): string {
  if (value == null || !Number.isFinite(value) || value < 0) return 'Sin dato'
  const rounded = Math.trunc(value)
  return String(rounded).replace(/\B(?=(\d{3})+(?!\d))/g, '.')
}

export function isOfficialForecastExpired(
  forecast: ForecastInfo | null | undefined,
  nowMillis: number,
): boolean {
  if (!forecast) return true
  const validUntil = forecast.validoHasta
  if (!parseLocalDateParts(validUntil)) return true
  return localDateInAsuncion(nowMillis) > validUntil!
}

export function isShelterDirectoryExpired(
  shelters: SheltersInfo | null | undefined,
  nowMillis: number,
): boolean {
  if (!shelters) return true
  const validUntil = parseOffsetMillis(shelters.validUntil)
  if (validUntil == null) return true
  return nowMillis > validUntil
}

export function basinAverageLastDays(basin: RainBasin, days: number): number | null {
  if (days <= 0) return null
  const totals: number[] = []
  for (const point of basin.points) {
    if (point.daily.length < days) continue
    let total = 0
    let valid = true
    for (const entry of point.daily.slice(-days)) {
      const mm = entry.mm
      if (mm == null || !Number.isFinite(mm) || mm < 0) {
        valid = false
        break
      }
      total += mm
    }
    if (valid) totals.push(total)
  }
  if (totals.length === 0) return null
  return totals.reduce((sum, value) => sum + value, 0) / totals.length
}

export function normalizeSearch(raw: string): string {
  return raw
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .trim()
}

export function filterShelters(items: ShelterItem[], query: string): ShelterItem[] {
  const needle = normalizeSearch(query)
  if (needle.length === 0) return items
  return items.filter((item) =>
    [item.nombre, item.grupo, item.zona].some((value) =>
      value ? normalizeSearch(value).includes(needle) : false,
    ),
  )
}

export function firstSentence(text: string): string {
  const trimmed = text.trim()
  if (trimmed.length === 0) return ''
  const cut = trimmed.indexOf('. ')
  return cut > 0 ? trimmed.substring(0, cut + 1) : trimmed
}

export type { RiverStatus, WeatherCondition }

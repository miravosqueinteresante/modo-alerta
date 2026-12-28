import {
  isSafeDial,
  isSafeHttpsUrl,
  isSafeNewsUrl,
} from './urls'
import type {
  BasinRainInfo,
  CrisisInfo,
  CrisisLink,
  DailyRain,
  DmhAviso,
  EmergencyContact,
  EmergencyContactsInfo,
  ForecastInfo,
  ForecastStation,
  GuidanceInfo,
  GuidanceItem,
  GuidanceSections,
  HourlyWeather,
  LocationSnapshot,
  MilestoneKind,
  MilestoneRecord,
  NationalShelterContext,
  NewsInfo,
  NewsItem,
  OfficialAlertsInfo,
  RainBasin,
  RainPoint,
  RiverInfo,
  RiverLevel,
  RiverMilestone,
  RiverSource,
  RiverThresholds,
  RiverTrend,
  RoadEvent,
  RoadsServicesInfo,
  ShelterCity,
  ShelterItem,
  ShelterReference,
  SheltersInfo,
  Snapshot,
  WeatherCondition,
  WeatherInfo,
} from './types'

const EXPECTED_IDS = [
  'asuncion',
  'concepcion',
  'villeta',
  'pilar',
  'encarnacion',
  'ciudad_del_este',
] as const

const ALLOWED_STATUSES = new Set(['normal', 'alerta', 'critico', 'desastre', 'sin_dato'])
const ALLOWED_CONDITIONS = new Set(['clear', 'cloudy', 'rain', 'storm', 'unknown'])
const ALLOWED_SOURCES = new Set(['SIAGUAPY', 'DMH', 'SEN'])
const ALLOWED_MILESTONE_KINDS = new Set(['min_historico', 'ayer', 'actual', 'max_historico'])
const ALLOWED_RECORDS = new Set(['max_equal', 'new_max'])
const MAPS_HOSTS = new Set(['maps.app.goo.gl', 'maps.google.com', 'www.google.com', 'goo.gl'])
const DATE_RE = /^(\d{4})-(\d{2})-(\d{2})$/
const OFFSET_RE = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?(?:Z|[+-]\d{2}:\d{2})$/

type Raw = Record<string, unknown>

export class SnapshotParseError extends Error {
  constructor(message: string) {
    super(message)
    this.name = 'SnapshotParseError'
  }
}

function isRecord(value: unknown): value is Raw {
  return typeof value === 'object' && value !== null && !Array.isArray(value)
}

function record(value: unknown): Raw | null {
  return isRecord(value) ? value : null
}

function array(value: unknown): unknown[] {
  return Array.isArray(value) ? value : []
}

function text(value: unknown, maxLength: number): string | null {
  if (typeof value !== 'string') return null
  const cleaned = value
    .replace(/[\u0000-\u001F\u007F]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
    .slice(0, maxLength)
  return cleaned.length > 0 ? cleaned : null
}

function numberIn(value: unknown, min: number, max: number): number | null {
  return typeof value === 'number' && Number.isFinite(value) && value >= min && value <= max
    ? value
    : null
}

function intIn(value: unknown, min: number, max: number): number | null {
  return typeof value === 'number' &&
    Number.isFinite(value) &&
    Number.isInteger(value) &&
    value >= min &&
    value <= max
    ? value
    : null
}

function isLocalDate(value: unknown): value is string {
  if (typeof value !== 'string') return false
  const match = DATE_RE.exec(value)
  if (!match) return false
  const year = Number(match[1])
  const month = Number(match[2])
  const day = Number(match[3])
  if (month < 1 || month > 12 || day < 1 || day > 31) return false
  const date = new Date(Date.UTC(year, month - 1, day))
  return (
    date.getUTCFullYear() === year &&
    date.getUTCMonth() === month - 1 &&
    date.getUTCDate() === day
  )
}

function localDate(value: unknown): string | null {
  return isLocalDate(value) ? value : null
}

function isOffsetDateTime(value: unknown): value is string {
  if (typeof value !== 'string') return false
  const offset = value.indexOf('T')
  if (offset <= 0) return false
  if (!isLocalDate(value.slice(0, offset))) return false
  if (!OFFSET_RE.test(value)) return false
  return !Number.isNaN(Date.parse(value))
}

function offsetDateTime(value: unknown): string | null {
  return isOffsetDateTime(value) ? value : null
}

function source(value: unknown): RiverSource | null {
  return typeof value === 'string' && ALLOWED_SOURCES.has(value) ? (value as RiverSource) : null
}

export function parseSnapshot(raw: unknown): Snapshot {
  const root = record(raw)
  if (!root) throw new SnapshotParseError('JSON inválido')
  if (root.schema_version !== 1) {
    throw new SnapshotParseError(`schema_version no soportado: ${String(root.schema_version)}`)
  }
  if (!isOffsetDateTime(root.generated_at)) {
    throw new SnapshotParseError('generated_at inválido')
  }
  if (!Array.isArray(root.locations)) {
    throw new SnapshotParseError('ubicaciones ausentes')
  }
  const rawLocations = root.locations
  const ids = rawLocations.map((location) => (isRecord(location) ? location.id : null))
  if (
    ids.length !== EXPECTED_IDS.length ||
    EXPECTED_IDS.some((expected, index) => ids[index] !== expected)
  ) {
    throw new SnapshotParseError('ubicaciones esperadas ausentes o en orden incorrecto')
  }

  return {
    schemaVersion: 1,
    generatedAt: root.generated_at,
    timezone: typeof root.timezone === 'string' ? root.timezone : null,
    locations: rawLocations.map((location) => sanitizeLocation(location as Raw)),
    news: root.news == null ? null : sanitizeNews(record(root.news) ?? {}),
    crisis: root.crisis == null ? null : sanitizeCrisis(record(root.crisis) ?? {}),
  }
}

function sanitizeLocation(raw: Raw): LocationSnapshot {
  const riverRaw = record(raw.river)
  const weatherRaw = record(raw.weather)
  return {
    id: typeof raw.id === 'string' ? raw.id : '',
    name: text(raw.name, 80) ?? '',
    department: text(raw.department, 80),
    riverName: text(raw.river_name, 80),
    latitude: numberIn(raw.latitude, -90, 90),
    longitude: numberIn(raw.longitude, -180, 180),
    river: riverRaw ? sanitizeRiver(riverRaw) : null,
    weather: weatherRaw ? sanitizeWeather(weatherRaw) : null,
  }
}

function sanitizeRiver(raw: Raw): RiverInfo {
  const levelRaw = record(raw.level)
  const trendRaw = record(raw.trend)
  const thresholdsRaw = record(raw.thresholds)
  return {
    station: text(raw.station, 80),
    level: levelRaw ? sanitizeLevel(levelRaw) : null,
    trend: trendRaw ? sanitizeTrend(trendRaw) : null,
    milestones: sanitizeMilestones(array(raw.milestones)),
    thresholds: thresholdsRaw ? sanitizeThresholds(thresholdsRaw) : null,
  }
}

function sanitizeLevel(raw: Raw): RiverLevel {
  const status = typeof raw.status === 'string' && ALLOWED_STATUSES.has(raw.status)
    ? (raw.status as RiverLevel['status'])
    : 'sin_dato'
  return {
    valueM: numberIn(raw.value_m, -5, 45),
    status,
    observedAt: localDate(raw.observed_at),
    source: source(raw.source),
    sourceUrl: isSafeHttpsUrl(raw.source_url as string) ? (raw.source_url as string) : null,
  }
}

function sanitizeTrend(raw: Raw): RiverTrend {
  return {
    changeCm: numberIn(raw.change_cm, -500, 500),
    period: raw.period === '24h' ? '24h' : null,
    observedAt: localDate(raw.observed_at),
    source: source(raw.source),
    sourceUrl: isSafeHttpsUrl(raw.source_url as string) ? (raw.source_url as string) : null,
  }
}

function sanitizeThresholds(raw: Raw): RiverThresholds | null {
  const alertaM = numberIn(raw.alerta_m, -5, 45)
  const criticoM = numberIn(raw.critico_m, -5, 45)
  const desastreM = numberIn(raw.desastre_m, -5, 45)
  if (alertaM == null || criticoM == null || desastreM == null) return null
  if (!(alertaM < criticoM && criticoM < desastreM)) return null
  if (raw.source !== 'SIAGUAPY') return null
  if (!isSafeHttpsUrl(raw.source_url as string)) return null
  return {
    alertaM,
    criticoM,
    desastreM,
    source: 'SIAGUAPY',
    sourceUrl: raw.source_url as string,
  }
}

function sanitizeMilestones(items: unknown[]): RiverMilestone[] {
  const seen = new Set<string>()
  const cleaned: RiverMilestone[] = []
  for (const entry of items) {
    const raw = record(entry)
    if (!raw) continue
    const kind = typeof raw.kind === 'string' && ALLOWED_MILESTONE_KINDS.has(raw.kind)
      ? (raw.kind as MilestoneKind)
      : null
    if (!kind) continue
    const valueM = numberIn(raw.value_m, -5, 45)
    if (valueM == null) continue
    const observedAt = localDate(raw.observed_at)
    if (!observedAt) continue
    const src = source(raw.source)
    if (!src) continue
    const derived = raw.derived === true
    if (kind === 'ayer' && !derived) continue
    if (seen.has(kind)) continue
    seen.add(kind)
    const recordValue = typeof raw.record === 'string' && ALLOWED_RECORDS.has(raw.record)
      ? (raw.record as MilestoneRecord)
      : null
    cleaned.push({
      kind,
      valueM,
      observedAt,
      source: src,
      derived: kind === 'ayer',
      record: kind === 'actual' ? recordValue : null,
    })
    if (cleaned.length >= 6) break
  }
  const hasRecord = cleaned.some((m) => m.kind === 'actual' && m.record != null)
  return hasRecord ? cleaned.filter((m) => m.kind !== 'max_historico') : cleaned
}

function sanitizeWeather(raw: Raw): WeatherInfo {
  const condition = typeof raw.condition === 'string' && ALLOWED_CONDITIONS.has(raw.condition)
    ? (raw.condition as WeatherCondition)
    : 'unknown'
  const hourly = array(raw.hourly)
    .map((entry) => sanitizeHourly(record(entry)))
    .filter((entry): entry is HourlyWeather => entry != null)
    .slice(0, 25)
  return {
    modeledAt: offsetDateTime(raw.modeled_at),
    validFrom: offsetDateTime(raw.valid_from),
    validUntil: offsetDateTime(raw.valid_until),
    temperatureC: numberIn(raw.temperature_c, -10, 50),
    apparentTemperatureC: numberIn(raw.apparent_temperature_c, -10, 50),
    relativeHumidityPct: numberIn(raw.relative_humidity_pct, 0, 100),
    cloudCoverPct: numberIn(raw.cloud_cover_pct, 0, 100),
    precipitationMm: numberIn(raw.precipitation_mm, 0, 500),
    weatherCode:
      typeof raw.weather_code === 'number' &&
      Number.isFinite(raw.weather_code) &&
      Number.isInteger(raw.weather_code) &&
      raw.weather_code >= 0 &&
      raw.weather_code <= 99
        ? raw.weather_code
        : null,
    windSpeedKmh: numberIn(raw.wind_speed_kmh, 0, 300),
    condition,
    hourly,
    source: text(raw.source, 60),
    sourceUrl: isSafeHttpsUrl(raw.source_url as string) ? (raw.source_url as string) : null,
  }
}

function sanitizeHourly(raw: Raw | null): HourlyWeather | null {
  if (!raw) return null
  const time = offsetDateTime(raw.time)
  if (!time) return null
  return {
    time,
    precipitationMm: numberIn(raw.precipitation_mm, 0, 500),
    temperatureC: numberIn(raw.temperature_c, -10, 50),
    precipitationProbabilityPct: numberIn(raw.precipitation_probability_pct, 0, 100),
  }
}

function sanitizeNews(raw: Raw): NewsInfo {
  const items = array(raw.items)
    .map((entry) => sanitizeNewsItem(record(entry)))
    .filter((entry): entry is NewsItem => entry != null)
    .slice(0, 8)
  return {
    generatedAt: offsetDateTime(raw.generated_at),
    items,
  }
}

function sanitizeNewsItem(raw: Raw | null): NewsItem | null {
  if (!raw) return null
  const title = text(raw.title, 200)
  if (!title) return null
  if (!isSafeNewsUrl(raw.url as string)) return null
  return {
    id: text(raw.id, 32) ?? '',
    title,
    source: text(raw.source, 80),
    url: raw.url as string,
    publishedAt: offsetDateTime(raw.published_at),
    snippet: text(raw.snippet, 200),
  }
}

function sanitizeCrisis(raw: Raw): CrisisInfo {
  return {
    forecast: sanitizeForecast(record(raw.forecast)),
    emergencyContacts: sanitizeEmergencyContacts(record(raw.emergency_contacts)),
    shelters: sanitizeShelters(record(raw.shelters)),
    roadsServices: sanitizeRoadsServices(record(raw.roads_services)),
    officialAlerts: sanitizeOfficialAlerts(record(raw.official_alerts)),
    guidance: sanitizeGuidance(record(raw.guidance)),
    basinRain: sanitizeBasinRain(record(raw.basin_rain)),
  }
}

function sanitizeForecast(raw: Raw | null): ForecastInfo | null {
  if (!raw) return null
  const stations: ForecastStation[] = []
  for (const entry of array(raw.estaciones)) {
    const station = record(entry)
    if (!station) continue
    const locationId = typeof station.location_id === 'string' &&
      (EXPECTED_IDS as readonly string[]).includes(station.location_id)
      ? station.location_id
      : null
    if (!locationId) continue
    const minM = numberIn(station.min_m, -5, 45)
    const maxM = numberIn(station.max_m, -5, 45)
    if (minM == null || maxM == null || minM > maxM) continue
    const picoDesde = localDate(station.pico_desde)
    const picoHasta = localDate(station.pico_hasta)
    if (picoDesde && picoHasta && picoDesde > picoHasta) continue
    stations.push({
      locationId,
      minM,
      maxM,
      picoDesde,
      picoHasta,
      incertidumbreM: numberIn(station.incertidumbre_m, 0, 5),
    })
  }
  return {
    organismo: text(raw.organismo, 40),
    titulo: text(raw.titulo, 160),
    emitidoEn: localDate(raw.emitido_en),
    validoHasta: localDate(raw.valido_hasta),
    fuenteUrl: isSafeHttpsUrl(raw.fuente_url as string) ? (raw.fuente_url as string) : null,
    verifiedAt: localDate(raw.verified_at),
    nota: text(raw.nota, 300),
    estaciones: stations,
  }
}

function sanitizeEmergencyContacts(raw: Raw | null): EmergencyContactsInfo | null {
  if (!raw) return null
  const kinds = new Set(['short_code', 'phone', 'whatsapp'])
  const scopes = new Set(['national', 'city'])
  const costs = new Set(['free', 'not_verified'])
  const confidences = new Set(['verified', 'partial'])
  const items: EmergencyContact[] = []
  const seen = new Set<string>()
  for (const entry of array(raw.items)) {
    const item = record(entry)
    if (!item) continue
    const id = typeof item.id === 'string' && /^[a-z0-9_]{2,40}$/.test(item.id) ? item.id : null
    if (!id || seen.has(id)) continue
    if (typeof item.dial !== 'string' || !isSafeDial(item.dial)) continue
    const kind = typeof item.kind === 'string' && kinds.has(item.kind)
      ? (item.kind as EmergencyContact['kind'])
      : null
    const scope = typeof item.scope === 'string' && scopes.has(item.scope)
      ? (item.scope as EmergencyContact['scope'])
      : null
    if (!kind || !scope) continue
    const cityId = typeof item.city_id === 'string' &&
      (EXPECTED_IDS as readonly string[]).includes(item.city_id)
      ? item.city_id
      : null
    if (scope === 'city' && !cityId) continue
    const label = text(item.label, 120)
    const number = text(item.number, 30)
    if (!label || !number) continue
    seen.add(id)
    items.push({
      id,
      label,
      number,
      dial: item.dial,
      kind,
      scope,
      cityId,
      cost: typeof item.cost === 'string' && costs.has(item.cost) ? item.cost : null,
      confidence:
        typeof item.confidence === 'string' && confidences.has(item.confidence)
          ? item.confidence
          : null,
      verifiedAt: localDate(item.verified_at),
      sourceUrl: isSafeHttpsUrl(item.source_url as string) ? (item.source_url as string) : null,
      note: text(item.note, 220),
    })
  }
  return {
    generatedAt: offsetDateTime(raw.generated_at),
    verifiedAt: localDate(raw.verified_at),
    sourceNote: text(raw.source_note, 300),
    items,
  }
}

function sanitizeMapsUrl(value: unknown): string | null {
  if (!isSafeHttpsUrl(value as string)) return null
  try {
    const host = new URL(value as string).hostname.toLowerCase()
    return MAPS_HOSTS.has(host) ? (value as string) : null
  } catch {
    return null
  }
}

function sanitizeShelters(raw: Raw | null): SheltersInfo | null {
  if (!raw) return null
  const cityRaw = record(raw.asuncion)
  let city: ShelterCity | null = null
  if (cityRaw) {
    const items: ShelterItem[] = []
    const seen = new Set<string>()
    for (const entry of array(cityRaw.items)) {
      const item = record(entry)
      if (!item) continue
      const id = text(item.id, 90)
      const nombre = text(item.nombre, 120)
      if (!id || !nombre || seen.has(id)) continue
      const lat = numberIn(item.lat, -90, 90)
      const lon = numberIn(item.lon, -180, 180)
      const hasCoords = lat != null && lon != null
      seen.add(id)
      items.push({
        id,
        nombre,
        zona: text(item.zona, 100),
        grupo: text(item.grupo, 60),
        mapsUrl: sanitizeMapsUrl(item.maps_url),
        capacidadFamilias: intIn(item.capacidad_familias, 0, 1_000_000),
        familiasReportadas: intIn(item.familias_reportadas, 0, 1_000_000),
        familiasFecha: localDate(item.familias_fecha),
        lat: hasCoords ? lat : null,
        lon: hasCoords ? lon : null,
        ocupacionActual: null,
        estadoOperativo: null,
      })
      if (items.length >= 500) break
    }
    city = {
      sourceName: text(cityRaw.source_name, 160),
      sourceUrl: isSafeHttpsUrl(cityRaw.source_url as string)
        ? (cityRaw.source_url as string)
        : null,
      sourceCutoff: localDate(cityRaw.source_cutoff),
      tipo: text(cityRaw.tipo, 60),
      nota: text(cityRaw.nota, 300),
      items,
    }
  }

  const references: ShelterReference[] = []
  for (const entry of array(raw.references)) {
    if (references.length >= 20) break
    const ref = record(entry)
    if (!ref) continue
    const cityId = typeof ref.city_id === 'string' &&
      (EXPECTED_IDS as readonly string[]).includes(ref.city_id)
      ? ref.city_id
      : null
    const cityName = text(ref.city_name, 60)
    const title = text(ref.title, 160)
    const description = text(ref.description, 500)
    if (!cityId || !cityName || !title || !description) continue
    references.push({
      cityId,
      cityName,
      title,
      description,
      tipo: text(ref.tipo, 60),
      sourceName: text(ref.source_name, 160),
      sourceUrl: isSafeHttpsUrl(ref.source_url as string)
        ? (ref.source_url as string)
        : null,
      date: text(ref.date, 30),
      nota: text(ref.nota, 220),
    })
  }

  const nationalRaw = record(raw.national_context)
  const national: NationalShelterContext | null = nationalRaw
    ? {
        count: intIn(nationalRaw.count, 0, 100_000),
        label: text(nationalRaw.label, 160),
        source: text(nationalRaw.source, 120),
        sourceUrl: isSafeHttpsUrl(nationalRaw.source_url as string)
          ? (nationalRaw.source_url as string)
          : null,
        date: text(nationalRaw.date, 30),
        note: text(nationalRaw.note, 220),
      }
    : null

  return {
    generatedAt: offsetDateTime(raw.generated_at),
    sourceCutoff: localDate(raw.source_cutoff),
    verifiedAt: localDate(raw.verified_at),
    validUntil: offsetDateTime(raw.valid_until),
    nationalContext: national,
    asuncion: city,
    references,
  }
}

function sanitizeLinks(entries: unknown[]): CrisisLink[] {
  const links: CrisisLink[] = []
  const seen = new Set<string>()
  for (const entry of entries) {
    if (links.length >= 25) break
    const raw = record(entry)
    if (!raw) continue
    const id = text(raw.id, 60)
    const label = text(raw.label, 160)
    if (!id || !label || seen.has(id)) continue
    if (!isSafeHttpsUrl(raw.url as string)) continue
    seen.add(id)
    links.push({
      id,
      label,
      url: raw.url as string,
      kind: text(raw.kind, 40),
      note: text(raw.note, 220),
    })
  }
  return links
}

function sanitizeRoadsServices(raw: Raw | null): RoadsServicesInfo | null {
  if (!raw) return null
  const events: RoadEvent[] = []
  for (const entry of array(raw.events)) {
    if (events.length >= 50) break
    const event = record(entry)
    if (!event) continue
    const id = text(event.id, 80)
    const descripcion = text(event.descripcion, 400)
    const fuenteUrl = isSafeHttpsUrl(event.fuente_url as string)
      ? (event.fuente_url as string)
      : null
    const vigenciaHasta = offsetDateTime(event.vigencia_hasta)
    if (!id || !descripcion || !fuenteUrl || !vigenciaHasta) continue
    const fechaRaw = event.fecha_reporte_fuente
    const fechaReporteFuente =
      isOffsetDateTime(fechaRaw) || isLocalDate(fechaRaw) ? fechaRaw : null
    events.push({
      id,
      tipo: text(event.tipo, 40),
      jurisdiccion: text(event.jurisdiccion, 80),
      ubicacion: text(event.ubicacion, 160),
      estado: text(event.estado, 40),
      descripcion,
      fuenteNombre: text(event.fuente_nombre, 160),
      fuenteUrl,
      fechaReporteFuente,
      verificadoEn: localDate(event.verificado_en),
      vigenciaHasta,
    })
  }
  return {
    updatedAt: offsetDateTime(raw.updated_at),
    links: sanitizeLinks(array(raw.links)),
    events,
  }
}

function sanitizeOfficialAlerts(raw: Raw | null): OfficialAlertsInfo | null {
  if (!raw) return null
  let aviso: DmhAviso | null = null
  const avisoRaw = record(raw.dmh_aviso)
  if (avisoRaw) {
    const fenomeno = text(avisoRaw.fenomeno, 300)
    const zona = text(avisoRaw.zona, 200)
    const departamentos = text(avisoRaw.departamentos, 300)
    if (fenomeno && zona && departamentos) {
      aviso = {
        fenomeno,
        fecha: localDate(avisoRaw.fecha),
        hora: text(avisoRaw.hora, 20),
        emitidoEn: offsetDateTime(avisoRaw.emitido_en),
        zona,
        departamentos,
        fuenteUrl: isSafeHttpsUrl(avisoRaw.fuente_url as string)
          ? (avisoRaw.fuente_url as string)
          : null,
      }
    }
  }
  return {
    fetchedAt: offsetDateTime(raw.fetched_at),
    dmhAviso: aviso,
    links: sanitizeLinks(array(raw.links)),
  }
}

function sanitizeGuidance(raw: Raw | null): GuidanceInfo | null {
  if (!raw) return null
  const sanitizeItems = (entries: unknown[]): GuidanceItem[] => {
    const items: GuidanceItem[] = []
    for (const entry of entries) {
      if (items.length >= 8) break
      const item = record(entry)
      if (!item) continue
      const title = text(item.title, 80)
      const body = text(item.text, 700)
      if (!title || !body) continue
      items.push({ title, text: body })
    }
    return items
  }
  const sectionsRaw = record(raw.sections)
  const sections: GuidanceSections | null = sectionsRaw
    ? {
        antes: sanitizeItems(array(sectionsRaw.antes)),
        durante: sanitizeItems(array(sectionsRaw.durante)),
        despues: sanitizeItems(array(sectionsRaw.despues)),
      }
    : null
  return {
    version: text(raw.version, 40),
    attribution: text(raw.attribution, 400),
    disclaimer: text(raw.disclaimer, 300),
    sections,
  }
}

function sanitizeBasinRain(raw: Raw | null): BasinRainInfo | null {
  if (!raw) return null
  const basins: RainBasin[] = []
  for (const entry of array(raw.basins)) {
    if (basins.length >= 4) break
    const basinRaw = record(entry)
    if (!basinRaw) continue
    const id = text(basinRaw.id, 40)
    const name = text(basinRaw.name, 120)
    if (!id || !name) continue
    const points: RainPoint[] = []
    for (const pointEntry of array(basinRaw.points)) {
      if (points.length >= 4) break
      const pointRaw = record(pointEntry)
      if (!pointRaw) continue
      const pointName = text(pointRaw.name, 80)
      if (!pointName) continue
      const dailyByDate = new Map<string, DailyRain>()
      for (const dayEntry of array(pointRaw.daily)) {
        const day = record(dayEntry)
        if (!day) continue
        const date = localDate(day.date)
        const mm = numberIn(day.mm, 0, 500)
        if (!date || mm == null) continue
        dailyByDate.set(date, { date, mm })
      }
      const daily = [...dailyByDate.values()]
        .sort((a, b) => (a.date ?? '').localeCompare(b.date ?? ''))
        .slice(-31)
      if (daily.length < 30) continue
      points.push({
        name: pointName,
        lat: numberIn(pointRaw.lat, -90, 90),
        lon: numberIn(pointRaw.lon, -180, 180),
        daily,
      })
    }
    if (points.length < 2) continue
    basins.push({ id, name, points })
  }
  return {
    modeledAt: offsetDateTime(raw.modeled_at),
    provider: raw.provider === 'Open-Meteo' ? 'Open-Meteo' : null,
    sourceUrl: isSafeHttpsUrl(raw.source_url as string) ? (raw.source_url as string) : null,
    label: text(raw.label, 220),
    basins,
    officialLinks: sanitizeLinks(array(raw.official_links)),
  }
}

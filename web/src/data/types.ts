export type RiverStatus = 'normal' | 'alerta' | 'critico' | 'desastre' | 'sin_dato'
export type WeatherCondition = 'clear' | 'cloudy' | 'rain' | 'storm' | 'unknown'
export type RiverSource = 'SIAGUAPY' | 'DMH' | 'SEN'
export type MilestoneKind = 'min_historico' | 'ayer' | 'actual' | 'max_historico'
export type MilestoneRecord = 'max_equal' | 'new_max'

export interface Snapshot {
  schemaVersion: number
  generatedAt: string
  timezone: string | null
  locations: LocationSnapshot[]
  news: NewsInfo | null
  crisis: CrisisInfo | null
}

export interface LocationSnapshot {
  id: string
  name: string
  department: string | null
  riverName: string | null
  latitude: number | null
  longitude: number | null
  river: RiverInfo | null
  weather: WeatherInfo | null
}

export interface RiverInfo {
  station: string | null
  level: RiverLevel | null
  trend: RiverTrend | null
  milestones: RiverMilestone[]
  thresholds: RiverThresholds | null
}

export interface RiverThresholds {
  alertaM: number | null
  criticoM: number | null
  desastreM: number | null
  source: string | null
  sourceUrl: string | null
}

export interface RiverMilestone {
  kind: MilestoneKind
  valueM: number | null
  observedAt: string | null
  source: RiverSource | null
  derived: boolean
  record: MilestoneRecord | null
}

export interface RiverLevel {
  valueM: number | null
  status: RiverStatus
  observedAt: string | null
  source: RiverSource | null
  sourceUrl: string | null
}

export interface RiverTrend {
  changeCm: number | null
  period: string | null
  observedAt: string | null
  source: RiverSource | null
  sourceUrl: string | null
}

export interface WeatherInfo {
  modeledAt: string | null
  validFrom: string | null
  validUntil: string | null
  temperatureC: number | null
  apparentTemperatureC: number | null
  relativeHumidityPct: number | null
  cloudCoverPct: number | null
  precipitationMm: number | null
  weatherCode: number | null
  windSpeedKmh: number | null
  condition: WeatherCondition
  hourly: HourlyWeather[]
  source: string | null
  sourceUrl: string | null
}

export interface HourlyWeather {
  time: string | null
  precipitationMm: number | null
  temperatureC: number | null
  precipitationProbabilityPct: number | null
}

export interface NewsInfo {
  generatedAt: string | null
  items: NewsItem[]
}

export interface NewsItem {
  id: string
  title: string
  source: string | null
  url: string | null
  publishedAt: string | null
  snippet: string | null
}

export interface CrisisInfo {
  forecast: ForecastInfo | null
  emergencyContacts: EmergencyContactsInfo | null
  shelters: SheltersInfo | null
  roadsServices: RoadsServicesInfo | null
  officialAlerts: OfficialAlertsInfo | null
  guidance: GuidanceInfo | null
  basinRain: BasinRainInfo | null
}

export interface ForecastInfo {
  organismo: string | null
  titulo: string | null
  emitidoEn: string | null
  validoHasta: string | null
  fuenteUrl: string | null
  verifiedAt: string | null
  nota: string | null
  estaciones: ForecastStation[]
}

export interface ForecastStation {
  locationId: string
  minM: number | null
  maxM: number | null
  picoDesde: string | null
  picoHasta: string | null
  incertidumbreM: number | null
}

export interface EmergencyContactsInfo {
  generatedAt: string | null
  verifiedAt: string | null
  sourceNote: string | null
  items: EmergencyContact[]
}

export interface EmergencyContact {
  id: string
  label: string
  number: string
  dial: string
  kind: 'short_code' | 'phone' | 'whatsapp'
  scope: 'national' | 'city'
  cityId: string | null
  cost: string | null
  confidence: string | null
  verifiedAt: string | null
  sourceUrl: string | null
  note: string | null
}

export interface SheltersInfo {
  generatedAt: string | null
  sourceCutoff: string | null
  verifiedAt: string | null
  validUntil: string | null
  nationalContext: NationalShelterContext | null
  asuncion: ShelterCity | null
  references: ShelterReference[]
}

export interface NationalShelterContext {
  count: number | null
  label: string | null
  source: string | null
  sourceUrl: string | null
  date: string | null
  note: string | null
}

export interface ShelterCity {
  sourceName: string | null
  sourceUrl: string | null
  sourceCutoff: string | null
  tipo: string | null
  nota: string | null
  items: ShelterItem[]
}

export interface ShelterItem {
  id: string
  nombre: string
  zona: string | null
  grupo: string | null
  mapsUrl: string | null
  capacidadFamilias: number | null
  familiasReportadas: number | null
  familiasFecha: string | null
  lat: number | null
  lon: number | null
  ocupacionActual: null
  estadoOperativo: null
}

export interface ShelterReference {
  cityId: string | null
  cityName: string | null
  title: string | null
  description: string | null
  tipo: string | null
  sourceName: string | null
  sourceUrl: string | null
  date: string | null
  nota: string | null
}

export interface CrisisLink {
  id: string
  label: string
  url: string
  kind: string | null
  note: string | null
}

export interface RoadsServicesInfo {
  updatedAt: string | null
  links: CrisisLink[]
  events: RoadEvent[]
}

export interface RoadEvent {
  id: string
  tipo: string | null
  jurisdiccion: string | null
  ubicacion: string | null
  estado: string | null
  descripcion: string | null
  fuenteNombre: string | null
  fuenteUrl: string | null
  fechaReporteFuente: string | null
  verificadoEn: string | null
  vigenciaHasta: string | null
}

export interface OfficialAlertsInfo {
  fetchedAt: string | null
  dmhAviso: DmhAviso | null
  links: CrisisLink[]
}

export interface DmhAviso {
  fenomeno: string | null
  fecha: string | null
  hora: string | null
  emitidoEn: string | null
  zona: string | null
  departamentos: string | null
  fuenteUrl: string | null
}

export interface GuidanceInfo {
  version: string | null
  attribution: string | null
  disclaimer: string | null
  sections: GuidanceSections | null
}

export interface GuidanceSections {
  antes: GuidanceItem[]
  durante: GuidanceItem[]
  despues: GuidanceItem[]
}

export interface GuidanceItem {
  title: string
  text: string
}

export interface BasinRainInfo {
  modeledAt: string | null
  provider: string | null
  sourceUrl: string | null
  label: string | null
  basins: RainBasin[]
  officialLinks: CrisisLink[]
}

export interface RainBasin {
  id: string
  name: string
  points: RainPoint[]
}

export interface RainPoint {
  name: string
  lat: number | null
  lon: number | null
  daily: DailyRain[]
}

export interface DailyRain {
  date: string | null
  mm: number | null
}

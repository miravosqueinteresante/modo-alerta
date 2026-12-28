import { describe, expect, it } from 'vitest'
import { FIXTURE_NOW_MS, readSnapshotFixtureRaw } from '../test/fixtures'
import { parseSnapshot } from './parser'
import {
  basinAverageLastDays,
  conditionLabel,
  filterShelters,
  firstSentence,
  formatAge,
  formatCount,
  formatDate,
  formatDateFull,
  formatDateTime,
  formatLevel,
  formatMeterRange,
  formatMm,
  formatPeakWindow,
  formatPercent,
  formatRelativeTime,
  formatTemp,
  formatTrend,
  formatUncertainty,
  formatWind,
  isForecastExpired,
  isOfficialForecastExpired,
  isShelterDirectoryExpired,
  rainNext24h,
  rainNext3h,
  rainNowLabel,
  rainProbabilityNext24h,
  rainProbabilityNext3h,
  statusLabel,
  tempMax24h,
  tempMin24h,
  thresholdRelation,
  trendArrow,
  weatherCodeLabel,
  weatherConditionLabel,
} from './formatters'
import type { WeatherInfo } from './types'

const snapshot = parseSnapshot(readSnapshotFixtureRaw())
const location = snapshot.locations[0]
const weatherFixture = location.weather as WeatherInfo
const forecast = snapshot.crisis?.forecast ?? null
const shelters = snapshot.crisis?.shelters ?? null
const basin = snapshot.crisis?.basinRain?.basins[0]
const shelterItems = snapshot.crisis?.shelters?.asuncion?.items ?? []

describe('niveles, tendencias y estados', () => {
  it('formats level and trend with comma decimals and signs', () => {
    expect(formatLevel(9.17)).toBe('9,17 m')
    expect(formatLevel(9.01)).toBe('9,01 m')
    expect(formatLevel(null)).toBe('Sin dato')
    expect(formatTrend(14)).toBe('+14 cm')
    expect(formatTrend(-118)).toBe('-118 cm')
    expect(formatTrend(0)).toBe('0 cm')
    expect(formatTrend(null)).toBe('Sin dato')
    expect(trendArrow(8)).toBe('↑')
    expect(trendArrow(-118)).toBe('↓')
    expect(trendArrow(0)).toBe('→')
  })

  it('translates status and weather enums safely', () => {
    expect(statusLabel('critico')).toBe('Crítico')
    expect(statusLabel('normal')).toBe('Normal')
    expect(statusLabel('otro' as never)).toBe('Sin dato')
    expect(conditionLabel('rain')).toBe('Lluvia')
    expect(conditionLabel('storm')).toBe('Tormenta')
    expect(conditionLabel('nope' as never)).toBe('Sin dato')
    expect(weatherCodeLabel(0)).toBe('Despejado')
    expect(weatherCodeLabel(2)).toBe('Parcialmente nublado')
    expect(weatherCodeLabel(51)).toBe('Llovizna')
    expect(weatherCodeLabel(65)).toBe('Lluvia fuerte')
    expect(weatherCodeLabel(81)).toBe('Chaparrones')
    expect(weatherCodeLabel(95)).toBe('Tormenta')
    expect(weatherCodeLabel(99)).toBe('Tormenta con granizo')
    expect(weatherCodeLabel(120)).toBeNull()
    expect(weatherCodeLabel(null)).toBeNull()
    expect(weatherConditionLabel({ ...weatherFixture, weatherCode: 51, condition: 'cloudy' })).toBe('Llovizna')
    expect(weatherConditionLabel({ ...weatherFixture, weatherCode: null, condition: 'cloudy' })).toBe('Nublado')
    expect(weatherConditionLabel(null)).toBe('Sin dato')
  })
})

describe('clima y lluvia', () => {
  it('formats rain labels, temperature, wind, percent and millimeters', () => {
    expect(rainNowLabel({ ...weatherFixture, precipitationMm: 0.4 })).toBe('Lloviendo ahora · 0,4 mm')
    expect(rainNowLabel({ ...weatherFixture, precipitationMm: 0 })).toBe('Sin precipitación ahora')
    expect(rainNowLabel({ ...weatherFixture, precipitationMm: null })).toBeNull()
    expect(formatTemp(29.8)).toBe('29,8 °C')
    expect(formatTemp(null)).toBe('Sin dato')
    expect(formatWind(11.4)).toBe('11,4 km/h')
    expect(formatWind(null)).toBe('Sin dato')
    expect(formatPercent(65.6)).toBe('66 %')
    expect(formatPercent(null)).toBe('Sin dato')
    expect(formatMm(12)).toBe('12 mm')
    expect(formatMm(12.46)).toBe('12,5 mm')
    expect(formatMm(null)).toBe('Sin dato')
  })

  it('computes next rain, probability and temperature extremes from hourly series', () => {
    const now = Date.parse('2026-12-27T17:30:00-03:00')
    const validUntil = '2026-12-28T20:00:00-03:00'
    const shortWeather: WeatherInfo = {
      ...weatherFixture,
      validUntil,
      hourly: [
        { time: '2026-12-27T18:00:00-03:00', precipitationMm: 1, temperatureC: 25, precipitationProbabilityPct: 60 },
        { time: '2026-12-27T19:00:00-03:00', precipitationMm: 2, temperatureC: 27, precipitationProbabilityPct: 80 },
        { time: '2026-12-27T20:00:00-03:00', precipitationMm: 3, temperatureC: 26, precipitationProbabilityPct: 70 },
      ],
    }
    expect(rainNext3h(shortWeather, now)).toBe(6)
    expect(rainNext24h(shortWeather, now)).toBeNull()
    expect(rainProbabilityNext3h(shortWeather, now)).toBe(80)
    expect(rainProbabilityNext24h(shortWeather, now)).toBeNull()
    expect(tempMax24h(shortWeather, now)).toBeNull()
    expect(tempMin24h(shortWeather, now)).toBeNull()

    const baseHour = Date.parse('2026-12-27T18:00:00-03:00')
    const hourly = Array.from({ length: 12 }, (_, index) => ({
      time: new Date(baseHour + index * 60 * 60 * 1000).toISOString(),
      precipitationMm: 1,
      temperatureC: 20 + index,
      precipitationProbabilityPct: 50 + index * 3,
    }))
    const fullWeather: WeatherInfo = { ...weatherFixture, validUntil, hourly }
    expect(rainNext3h(fullWeather, now)).toBe(3)
    expect(rainNext24h(fullWeather, now)).toBe(12)
    expect(rainProbabilityNext3h(fullWeather, now)).toBe(56)
    expect(rainProbabilityNext24h(fullWeather, now)).toBe(83)
    expect(tempMax24h(fullWeather, now)).toBe(31)
    expect(tempMin24h(fullWeather, now)).toBe(20)
  })

  it('marks expired weather forecasts fail-closed', () => {
    expect(isForecastExpired(weatherFixture, FIXTURE_NOW_MS)).toBe(false)
    expect(isForecastExpired(weatherFixture, Date.parse('2026-12-29T00:00:00-03:00'))).toBe(true)
    expect(isForecastExpired(null, FIXTURE_NOW_MS)).toBe(true)
  })
})

describe('fechas y textos', () => {
  it('formats dates, datetimes and ages in America/Asuncion', () => {
    expect(formatDate('2026-12-27')).toBe('27/12')
    expect(formatDate('2026-13-40')).toBe('Sin dato')
    expect(formatDate(null)).toBe('Sin dato')
    expect(formatDateFull('2026-12-27')).toBe('27/12/2026')
    expect(formatDateTime('2026-12-27T17:30:00-03:00')).toBe('27/12 17:30')
    expect(formatDateTime('2026-12-28T01:30:00Z')).toBe('27/12 22:30')
    expect(formatDateTime(null)).toBe('Sin dato')
    expect(formatAge(30_000)).toBe('recién')
    expect(formatAge(2 * 60 * 60 * 1000)).toBe('hace 2 h')
    expect(formatAge(26 * 60 * 60 * 1000)).toBe('hace 1 d')
    expect(formatAge(null)).toBe('antigüedad desconocida')
    expect(formatRelativeTime('2026-12-27T17:30:00-03:00', FIXTURE_NOW_MS)).toBe('hace 2 h')
    expect(formatRelativeTime('mala', FIXTURE_NOW_MS)).toBe('antigüedad desconocida')
  })

  it('formats thresholds, ranges, forecast windows and counts', () => {
    expect(thresholdRelation(9.17, 8)).toBe('1,17 m sobre')
    expect(thresholdRelation(9.37, 9.5)).toBe('faltan 0,13 m')
    expect(thresholdRelation(8, 8)).toBe('en el umbral')
    expect(thresholdRelation(null, 8)).toBe('Sin dato')
    expect(formatMeterRange(9.5, 9.7)).toBe('9,50–9,70 m')
    expect(formatMeterRange(9.7, 9.7)).toBe('9,70 m')
    expect(formatMeterRange(null, 9.7)).toBe('Sin dato')
    expect(formatPeakWindow('2026-12-26', '2027-01-05')).toBe('26/12–05/01')
    expect(formatPeakWindow('2026-12-26', '2026-12-26')).toBe('26/12')
    expect(formatPeakWindow(null, null)).toBeNull()
    expect(formatUncertainty(0.2)).toBe('±0,20 m')
    expect(formatUncertainty(null)).toBeNull()
    expect(formatCount(1100)).toBe('1.100')
    expect(formatCount(null)).toBe('Sin dato')
    expect(formatCount(-1)).toBe('Sin dato')
  })
})

describe('vencimiento, cuencas y búsqueda', () => {
  it('checks official forecast and shelter directory expiry', () => {
    expect(isOfficialForecastExpired(forecast, FIXTURE_NOW_MS)).toBe(false)
    expect(isOfficialForecastExpired(forecast, Date.parse('2027-01-06T00:00:00-03:00'))).toBe(true)
    expect(isOfficialForecastExpired(null, FIXTURE_NOW_MS)).toBe(true)
    expect(isShelterDirectoryExpired(shelters, FIXTURE_NOW_MS)).toBe(false)
    expect(isShelterDirectoryExpired(shelters, Date.parse('2026-12-31T00:00:00-03:00'))).toBe(true)
    expect(isShelterDirectoryExpired(null, FIXTURE_NOW_MS)).toBe(true)
  })

  it('averages basin rainfall over the last N days', () => {
    expect(basinAverageLastDays(basin!, 7)).toBeCloseTo(10.5)
    expect(basinAverageLastDays(basin!, 14)).toBeCloseTo(21)
    expect(basinAverageLastDays(basin!, 30)).toBeCloseTo(45)
    expect(basinAverageLastDays(basin!, 0)).toBeNull()
    expect(basinAverageLastDays(basin!, 31)).toBeNull()
  })

  it('filters shelters ignoring case and accents and extracts first sentences', () => {
    expect(filterShelters(shelterItems, 'canadon').map((i) => i.nombre)).toEqual([
      'Cañadon Chaqueño',
    ])
    expect(filterShelters(shelterItems, 'NORTE').map((i) => i.nombre)).toEqual([
      'Cañadon Chaqueño',
      'EX COPACO',
    ])
    expect(filterShelters(shelterItems, '  ')).toHaveLength(3)
    expect(filterShelters(shelterItems, 'zzz')).toEqual([])
    expect(firstSentence('Cortá la luz. Si entra agua, no uses ascensores.')).toBe(
      'Cortá la luz.',
    )
    expect(firstSentence('Sin punto final')).toBe('Sin punto final')
    expect(firstSentence('')).toBe('')
  })
})

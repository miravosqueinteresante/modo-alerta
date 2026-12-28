import { describe, expect, it } from 'vitest'
import { readFallbackRaw, readSnapshotFixtureRaw } from '../test/fixtures'
import { SnapshotParseError, parseSnapshot } from './parser'

function clone<T>(value: T): any {
  return JSON.parse(JSON.stringify(value))
}

describe('parseSnapshot', () => {
  it('parses the shared fixture with six locations and crisis data', () => {
    const s = parseSnapshot(readSnapshotFixtureRaw())
    expect(s.schemaVersion).toBe(1)
    expect(s.generatedAt).toBe('2026-12-27T17:30:00-03:00')
    expect(s.timezone).toBe('America/Asuncion')
    expect(s.locations.map((l) => l.id)).toEqual([
      'asuncion',
      'concepcion',
      'villeta',
      'pilar',
      'encarnacion',
      'ciudad_del_este',
    ])
    const a = s.locations[0]
    expect(a.river?.level).toMatchObject({
      valueM: 9.17,
      status: 'desastre',
      observedAt: '2026-12-27',
      source: 'SIAGUAPY',
    })
    expect(a.river?.trend).toMatchObject({ changeCm: 8, period: '24h', source: 'DMH' })
    expect(a.riverName).toBe('Río Paraguay')
    expect(a.river?.thresholds).toMatchObject({
      alertaM: 4.5,
      criticoM: 5.5,
      desastreM: 8,
      source: 'SIAGUAPY',
    })
    expect(a.river?.milestones.map((m) => m.kind)).toEqual([
      'min_historico',
      'ayer',
      'actual',
    ])
    expect(a.river?.milestones.find((m) => m.kind === 'actual')?.record).toBe('max_equal')
    expect(s.locations[1].river?.milestones.find((m) => m.kind === 'ayer')?.derived).toBe(true)
    expect(s.crisis?.forecast?.emitidoEn).toBe('2026-12-23')
    expect(s.crisis?.forecast?.validoHasta).toBe('2027-01-05')
    expect(s.crisis?.forecast?.estaciones?.[0]).toMatchObject({
      locationId: 'asuncion',
      minM: 9.5,
      maxM: 9.7,
      picoDesde: '2026-12-26',
      picoHasta: '2027-01-05',
      incertidumbreM: 0.2,
    })
    expect(s.crisis?.shelters?.asuncion?.items).toHaveLength(3)
    expect(s.crisis?.shelters?.asuncion?.items?.[0]).toMatchObject({
      nombre: 'Cañadon Chaqueño',
      ocupacionActual: null,
      estadoOperativo: null,
    })
    expect(s.crisis?.shelters?.validUntil).toBe('2026-12-30T23:59:59-03:00')
    expect(s.crisis?.emergencyContacts?.items).toHaveLength(11)
    expect(s.crisis?.basinRain?.basins).toHaveLength(2)
    expect(s.crisis?.basinRain?.basins[0].points[0].daily).toHaveLength(30)
    expect(s.crisis?.officialAlerts?.dmhAviso?.fenomeno).toBe('Lluvias con tormentas')
    expect(s.crisis?.guidance?.sections?.durante).toHaveLength(3)
  })

  it('tolerates snapshots without crisis, thresholds or river_name', () => {
    const raw = clone(readSnapshotFixtureRaw())
    delete raw.crisis
    raw.locations = raw.locations.map((l: any) => {
      const copy = { ...l }
      delete copy.river_name
      if (copy.river) {
        copy.river = { ...copy.river }
        delete copy.river.thresholds
      }
      return copy
    })
    const s = parseSnapshot(raw)
    expect(s.crisis).toBeNull()
    expect(s.locations[0].river?.thresholds).toBeNull()
    expect(s.locations[4].riverName).toBeNull()
    expect(s.locations[0].riverName).toBeNull()
  })

  it('rejects invalid shape, schema_version, generated_at and locations', () => {
    const raw = readSnapshotFixtureRaw()
    expect(() => parseSnapshot(null)).toThrow(SnapshotParseError)
    expect(() => parseSnapshot('texto')).toThrow(SnapshotParseError)
    expect(() => parseSnapshot({ ...raw, schema_version: 2 })).toThrow(SnapshotParseError)
    expect(() => parseSnapshot({ ...raw, generated_at: 'ayer' })).toThrow(SnapshotParseError)
    expect(() => parseSnapshot({ ...raw, locations: [] })).toThrow(SnapshotParseError)
    expect(() =>
      parseSnapshot({ ...raw, locations: (raw as any).locations.slice(1) }),
    ).toThrow(SnapshotParseError)
    expect(() =>
      parseSnapshot({
        ...raw,
        locations: [...(raw as any).locations].reverse(),
      }),
    ).toThrow(SnapshotParseError)
  })

  it('sanitizes numbers, enums, dates, hourly series and thresholds', () => {
    const raw = clone(readSnapshotFixtureRaw())
    const river = raw.locations[0].river
    river.level.value_m = 999
    river.level.status = 'raro'
    river.level.observed_at = '2026-99-99'
    river.level.source = 'OTRA'
    river.trend.change_cm = Number.NaN
    river.thresholds = {
      alerta_m: 9,
      critico_m: 5,
      desastre_m: 8,
      source: 'SIAGUAPY',
      source_url: 'https://siaguapy.mades.gov.py/x',
    }
    river.milestones = [
      { kind: 'ayer', value_m: 9.1, observed_at: '2026-12-26', source: 'DMH', derived: false },
      { kind: 'raro', value_m: 9.1, observed_at: '2026-12-26', source: 'DMH' },
      { kind: 'actual', value_m: 9.17, observed_at: '2026-12-27', source: 'SIAGUAPY', record: 'max_equal' },
      { kind: 'max_historico', value_m: 9.7, observed_at: '2026-12-25', source: 'DMH' },
    ]
    const weather = raw.locations[0].weather
    weather.temperature_c = 999
    weather.weather_code = 120
    weather.condition = 'lava'
    weather.hourly = Array.from({ length: 30 }, (_, i) => ({
      time: `2026-12-27T${String(i % 24).padStart(2, '0')}:00:00-03:00`,
      precipitation_mm: 0,
      temperature_c: 25,
    }))
    raw.locations[5].weather.hourly = []
    raw.crisis.forecast.valido_hasta = 'fecha-mala'
    raw.crisis.shelters.valid_until = 'fecha-mala'
    raw.crisis.guidance = null

    const s = parseSnapshot(raw)
    const a = s.locations[0]
    expect(a.river?.level).toMatchObject({
      valueM: null,
      status: 'sin_dato',
      observedAt: null,
      source: null,
    })
    expect(a.river?.trend?.changeCm).toBeNull()
    expect(a.river?.thresholds).toBeNull()
    expect(a.river?.milestones).toHaveLength(1)
    expect(a.river?.milestones.map((m) => m.kind)).toEqual(['actual'])
    expect(a.weather?.temperatureC).toBeNull()
    expect(a.weather?.weatherCode).toBeNull()
    expect(a.weather?.condition).toBe('unknown')
    expect(a.weather?.hourly).toHaveLength(25)
    expect(s.locations[5].weather?.hourly).toEqual([])
    expect(s.crisis?.forecast?.validoHasta).toBeNull()
    expect(s.crisis?.shelters?.validUntil).toBeNull()
    expect(s.crisis?.guidance).toBeNull()
  })

  it('drops unsafe news, copies no PII and nulls shelter occupancy', () => {
    const raw = clone(readSnapshotFixtureRaw())
    raw.news.items = [
      {
        id: 'safe12345678',
        title: '  Título <b>seguro</b>\u0001  ',
        source: 'ABC Color',
        url: 'https://www.abc.com.py/1',
        published_at: '2026-12-27T17:00:00-03:00',
        snippet: 'x'.repeat(250),
      },
      {
        id: 'evil12345678',
        title: 'Malicioso',
        source: 'ABC Color',
        url: 'javascript:alert(1)',
        published_at: '2026-12-27T17:00:00-03:00',
      },
      {
        id: 'other1234567',
        title: 'Otro host',
        source: 'Otro',
        url: 'https://evil.example/x',
        published_at: '2026-12-27T17:00:00-03:00',
      },
    ]
    const item = raw.crisis.shelters.asuncion.items[0]
    item.ocupacion_actual = 'lleno'
    item.estado_operativo = 'abierto'
    item.responsable = 'Persona Privada'
    item.telefono = '0981000000'
    raw.crisis.emergency_contacts.items.push({
      id: 'bad_contact',
      label: 'Malo',
      number: 'abc',
      dial: 'javascript:1',
      kind: 'phone',
      scope: 'national',
    })

    const s = parseSnapshot(raw)
    expect(s.news?.items).toHaveLength(1)
    expect(s.news?.items[0].title).toBe('Título <b>seguro</b>')
    expect(s.news?.items[0].snippet).toHaveLength(200)
    const shelter = s.crisis?.shelters?.asuncion?.items[0] as any
    expect(shelter.ocupacionActual).toBeNull()
    expect(shelter.estadoOperativo).toBeNull()
    expect('responsable' in shelter).toBe(false)
    expect('telefono' in shelter).toBe(false)
    expect('ocupacion_actual' in shelter).toBe(false)
    expect(s.crisis?.emergencyContacts?.items.some((c) => c.id === 'bad_contact')).toBe(false)
  })

  it('parses the embedded fallback snapshot and includes HOY news', () => {
    const s = parseSnapshot(readFallbackRaw())
    expect(s.locations).toHaveLength(6)
    expect(s.news?.items.some((i) => i.source === 'HOY')).toBe(true)
  })
})

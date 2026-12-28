import { describe, expect, it } from 'vitest'
import { readSnapshotFixtureRaw } from '../test/fixtures'
import { parseSnapshot } from '../data/parser'
import type { RiverInfo } from '../data/types'
import { buildChartModel, describeChart } from './chartModel'

const snapshot = parseSnapshot(readSnapshotFixtureRaw())
const asuncion = snapshot.locations[0]
const concepcion = snapshot.locations[1]

describe('buildChartModel', () => {
  it('orders recent evolution chronologically AYER then HOY', () => {
    const model = buildChartModel(concepcion.river as RiverInfo)!
    expect(model.trendPoints.map((p) => p.label)).toEqual(['AYER*', 'HOY'])
    expect(model.trendPoints.map((p) => p.valueM)).toEqual([9.69, 9.62])
    expect(model.trendPoints[0].isDerived).toBe(true)
    expect(model.trendPoints[1].isCurrent).toBe(true)
    expect(model.trendPoints.map((p) => p.dateLabel)).toEqual(['26/12/26', '27/12/26'])
    expect(model.historicalMax?.valueM).toBe(9.7)
    expect(model.historicalMax?.dateLabel).toBe('25/12/26')
    expect(model.historicalMin?.valueM).toBe(0.34)
    expect(model.historicalMin?.dateLabel).toBe('07/01/68')
    expect(model.rangeM).toBeCloseTo(0.52)
  })

  it('labels a record as HOY = MÁX HISTÓRICO and omits historical max', () => {
    const model = buildChartModel(asuncion.river as RiverInfo)!
    const actual = model.trendPoints.find((p) => p.isCurrent)!
    expect(actual.label).toBe('HOY = MÁX HISTÓRICO')
    expect(actual.record).toBe('max_equal')
    expect(model.historicalMax).toBeNull()
    expect(model.historicalMin?.valueM).toBe(-1.61)
  })

  it('uses the current level as sole point when milestones are absent', () => {
    const river: RiverInfo = {
      station: 'Villeta',
      level: {
        valueM: 9.2,
        status: 'desastre',
        observedAt: '2026-12-27',
        source: 'SIAGUAPY',
        sourceUrl: 'https://siaguapy.mades.gov.py/alertas-hidrologicas',
      },
      trend: null,
      milestones: [],
      thresholds: null,
    }
    const model = buildChartModel(river)!
    expect(model.trendPoints).toHaveLength(1)
    expect(model.trendPoints[0].label).toBe('HOY')
    expect(model.historicalMax).toBeNull()
    expect(model.historicalMin).toBeNull()
    expect(describeChart('Villeta', model)).toBe(
      'Evolución de Villeta: HOY 9,20 m (27/12/26)',
    )
    expect(buildChartModel({ ...river, level: null })).toBeNull()
  })

  it('keeps the minimum 0.40 m scale span for tiny variations', () => {
    const river: RiverInfo = {
      station: 'Test',
      level: null,
      trend: null,
      milestones: [
        { kind: 'ayer', valueM: 9.1, observedAt: '2026-12-26', source: 'DMH', derived: true, record: null },
        { kind: 'actual', valueM: 9.12, observedAt: '2026-12-27', source: 'SIAGUAPY', derived: false, record: null },
      ],
      thresholds: null,
    }
    const model = buildChartModel(river)!
    expect(model.rangeM).toBeCloseTo(0.52)
    const wide: RiverInfo = {
      ...river,
      milestones: [
        { kind: 'ayer', valueM: 8, observedAt: '2026-12-26', source: 'DMH', derived: true, record: null },
        { kind: 'actual', valueM: 10, observedAt: '2026-12-27', source: 'SIAGUAPY', derived: false, record: null },
      ],
    }
    expect(buildChartModel(wide)!.rangeM).toBeCloseTo(2.6)
  })

  it('describes Concepción chart for accessibility exactly like Android', () => {
    const model = buildChartModel(concepcion.river as RiverInfo)!
    expect(describeChart('Concepción', model)).toBe(
      'Evolución de Concepción: AYER* 9,69 m (26/12/26), derivado de variación 24 h; ' +
        'HOY 9,62 m (27/12/26). Referencias: MÁX histórico 9,70 m (25/12/26); ' +
        'MÍN histórico 0,34 m (07/01/68)',
    )
  })
})

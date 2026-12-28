import { describe, expect, it } from 'vitest'
import { STALE_AFTER_MS, dataChipLabel, dataChipState } from './status'

describe('estado del chip de datos', () => {
  it('computes chip states with freshness threshold', () => {
    expect(STALE_AFTER_MS).toBe(3 * 60 * 60 * 1000)
    expect(dataChipState('remote', 60_000, false)).toBe('live')
    expect(dataChipState('remote', 4 * 60 * 60 * 1000, false)).toBe('stale')
    expect(dataChipState('cache', 60_000, false)).toBe('cache')
    expect(dataChipState('bundled', 60_000, false)).toBe('bundled')
    expect(dataChipState('remote', 60_000, true)).toBe('sync')
    expect(dataChipState(null, null, false)).toBe('stale')
  })

  it('renders Spanish HUD labels', () => {
    expect(dataChipLabel(dataChipState('remote', 60_000, false))).toBe('LIVE')
    expect(dataChipLabel(dataChipState('remote', 4 * 60 * 60 * 1000, false))).toBe(
      'DESACTUALIZADO',
    )
    expect(dataChipLabel(dataChipState('cache', 60_000, false))).toBe('CACHÉ')
    expect(dataChipLabel(dataChipState('bundled', 60_000, false))).toBe('RESPALDO')
    expect(dataChipLabel(dataChipState('remote', 60_000, true))).toBe('SYNC…')
  })
})

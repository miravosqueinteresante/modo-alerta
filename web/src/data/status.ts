export const STALE_AFTER_MS = 3 * 60 * 60 * 1000

export type SnapshotOrigin = 'remote' | 'cache' | 'bundled'
export type DataChipState = 'live' | 'stale' | 'cache' | 'bundled' | 'sync'

export function dataChipState(
  origin: SnapshotOrigin | null | undefined,
  ageMillis: number | null | undefined,
  isRefreshing: boolean,
): DataChipState {
  if (isRefreshing) return 'sync'
  if (origin === 'remote') {
    return ageMillis != null && ageMillis <= STALE_AFTER_MS ? 'live' : 'stale'
  }
  if (origin === 'cache') return 'cache'
  if (origin === 'bundled') return 'bundled'
  return 'stale'
}

export function dataChipLabel(state: DataChipState): string {
  switch (state) {
    case 'live':
      return 'LIVE'
    case 'stale':
      return 'DESACTUALIZADO'
    case 'cache':
      return 'CACHÉ'
    case 'bundled':
      return 'RESPALDO'
    case 'sync':
      return 'SYNC…'
  }
}

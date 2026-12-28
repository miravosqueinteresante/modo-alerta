import { formatAge, formatDateTime } from '../data/formatters'
import { STALE_AFTER_MS, type SnapshotOrigin } from '../data/status'

export interface StatusBannerProps {
  origin: SnapshotOrigin
  ageMillis: number | null
  generatedAt: string | null
  isRefreshing: boolean
  refreshError: string | null
  onRefresh: () => void
}

function bannerText(
  origin: SnapshotOrigin,
  ageMillis: number | null,
  generatedAt: string | null,
): string {
  const ageText = formatAge(ageMillis)
  if (origin === 'remote') {
    if (ageMillis != null && ageMillis > STALE_AFTER_MS) {
      return `Datos desactualizados · ${ageText}`
    }
    return ageText === 'recién' ? 'Actualizado recién' : `Actualizado ${ageText}`
  }
  if (origin === 'cache') return `Datos guardados · ${ageText}`
  return `Datos de respaldo · generado el ${formatDateTime(generatedAt)}`
}

export function StatusBanner({
  origin,
  ageMillis,
  generatedAt,
  isRefreshing,
  refreshError,
  onRefresh,
}: StatusBannerProps) {
  const freshRemote =
    origin === 'remote' && ageMillis != null && ageMillis <= STALE_AFTER_MS
  return (
    <div className="status-banner">
      <span
        className={`status-bar${freshRemote ? ' is-fresh' : ''}`}
        aria-hidden="true"
      />
      <div className="status-text">
        <span>{bannerText(origin, ageMillis, generatedAt)}</span>
        {refreshError && <span className="status-error">{refreshError}</span>}
      </div>
      <button
        type="button"
        className="btn btn-outline"
        onClick={onRefresh}
        disabled={isRefreshing}
      >
        ACTUALIZAR
      </button>
    </div>
  )
}

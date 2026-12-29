import { formatDateFull, formatDateTime } from '../data/formatters'
import type { OfficialAlertsInfo } from '../data/types'

export interface CrisisQuickRowProps {
  alerts: OfficialAlertsInfo | null
  onOpen: () => void
}

export function CrisisQuickRow({ alerts, onOpen }: CrisisQuickRowProps) {
  const aviso = alerts?.dmhAviso ?? null
  const summary = !alerts ? (
    <span id="quick-alert-summary" className="quick-alert is-empty">
      Sin alertas oficiales cargadas · consultá DMH y SEN/SATSEN.
    </span>
  ) : aviso ? (
    <span id="quick-alert-summary" className="quick-alert is-active">
      <span className="quick-alert-dot" aria-hidden="true" />
      <span className="quick-alert-copy">
        <span className="quick-alert-kicker">
          AVISO DMH VIGENTE · {formatDateFull(aviso.fecha)}
        </span>
        <span className="quick-alert-text">{aviso.fenomeno}</span>
      </span>
    </span>
  ) : (
    <span id="quick-alert-summary" className="quick-alert">
      Sin aviso DMH vigente · consultado {formatDateTime(alerts.fetchedAt)}
    </span>
  )

  return (
    <button
      type="button"
      className="crisis-quick-row"
      aria-label="Abrir alerta y centro de crisis"
      aria-describedby="quick-alert-summary"
      onClick={onOpen}
    >
      <span className="quick-bar" aria-hidden="true" />
      <span className="quick-copy">
        <span className="quick-title">ALERTA Y CENTRO DE CRISIS</span>
        <span className="quick-subtitle">Alertas · albergues · guía · rutas</span>
        {summary}
      </span>
      <span className="quick-action">ABRIR</span>
    </button>
  )
}

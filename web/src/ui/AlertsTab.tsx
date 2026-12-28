import { formatDateFull, formatDateTime } from '../data/formatters'
import type { OfficialAlertsInfo } from '../data/types'
import { SafeLink } from './SafeLink'

export interface AlertsTabProps {
  alerts: OfficialAlertsInfo | null
}

export function AlertsTab({ alerts }: AlertsTabProps) {
  if (!alerts) {
    return (
      <p className="empty-note">
        Sin alertas oficiales cargadas. Consultá DMH y SEN/SATSEN.
      </p>
    )
  }
  const aviso = alerts.dmhAviso
  return (
    <div className="alerts-tab">
      {aviso ? (
        <>
          <article className="aviso-card">
            <p className="aviso-kicker">AVISO DMH VIGENTE</p>
            <p className="aviso-title">{aviso.fenomeno}</p>
            <p className="aviso-meta">
              Emitido {formatDateFull(aviso.fecha)} {aviso.hora ?? ''} · {aviso.zona ?? ''}
            </p>
            <p className="aviso-meta">{aviso.departamentos}</p>
          </article>
          {aviso.fuenteUrl && (
            <SafeLink url={aviso.fuenteUrl} kind="https" className="compact-link-row">
              <span className="compact-link-copy">
                <span className="compact-link-label">Ver aviso oficial de DMH</span>
              </span>
              <span className="compact-link-action">ABRIR</span>
            </SafeLink>
          )}
        </>
      ) : (
        <article className="aviso-card is-empty">
          <p className="aviso-title">Sin aviso DMH vigente</p>
          <p className="aviso-meta">
            Consultado {formatDateTime(alerts.fetchedAt)} · verificá igual el aviso oficial.
          </p>
        </article>
      )}
      <div className="compact-link-list">
        {alerts.links
          .filter((link) => !(aviso && link.id === 'dmh_avisos'))
          .map((link) => (
            <SafeLink
              key={link.id}
              url={link.url}
              kind="https"
              className="compact-link-row"
            >
              <span className="compact-link-copy">
                <span className="compact-link-label">{link.label}</span>
              </span>
              <span className="compact-link-action">ABRIR</span>
            </SafeLink>
          ))}
      </div>
      <p className="empty-note">SEN no publica feed de alertas; SATSEN es la app oficial.</p>
    </div>
  )
}

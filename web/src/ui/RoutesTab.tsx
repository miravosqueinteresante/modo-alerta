import type { RoadEvent, RoadsServicesInfo } from '../data/types'
import { SafeLink } from './SafeLink'

export interface RoutesTabProps {
  section: RoadsServicesInfo | null
  nowMs: number
}

function isExpired(event: RoadEvent, nowMs: number): boolean {
  if (!event.vigenciaHasta) return true
  const validUntil = Date.parse(event.vigenciaHasta)
  return Number.isNaN(validUntil) || nowMs > validUntil
}

export function RoutesTab({ section, nowMs }: RoutesTabProps) {
  if (!section) {
    return (
      <p className="empty-note">Sin enlaces cargados. Consultá MOPC, ANDE y ESSAP.</p>
    )
  }
  const activeEvents = section.events.filter((event) => !isExpired(event, nowMs))
  const expiredCount = section.events.length - activeEvents.length
  return (
    <div className="routes-tab">
      <p className="tab-lead">
        Enlaces oficiales. Si no hay dato reciente, abrí la fuente; no asumas que no hay
        cortes.
      </p>
      <div className="compact-link-list">
        {section.links.map((link) => (
          <SafeLink
            key={link.id}
            url={link.url}
            kind="https"
            className="compact-link-row"
          >
            <span className="compact-link-copy">
              <span className="compact-link-label">{link.label}</span>
              {link.note && <span className="compact-link-note">{link.note}</span>}
            </span>
            <span className="compact-link-action">ABRIR</span>
          </SafeLink>
        ))}
      </div>
      {activeEvents.length === 0 ? (
        <p className="empty-note">Sin eventos oficiales recientes cargados.</p>
      ) : (
        <div className="event-list">
          {activeEvents.map((event) => (
            <article className="event-card" key={event.id}>
              <p className="event-title">
                {(event.estado ?? '').toUpperCase()} · {event.ubicacion ?? ''}
              </p>
              <p className="event-description">{event.descripcion}</p>
              <p className="event-meta">
                {event.fuenteNombre ?? 'Sin dato'} · {event.fechaReporteFuente ?? 'Sin fecha'} ·
                vigente hasta {event.vigenciaHasta ?? 'Sin dato'}
              </p>
            </article>
          ))}
        </div>
      )}
      {expiredCount > 0 && (
        <p className="empty-note">
          {expiredCount} evento(s) vencido(s) oculto(s). Consultá la fuente oficial.
        </p>
      )}
    </div>
  )
}

import { basinAverageLastDays, formatDateTime, formatMm } from '../data/formatters'
import type { BasinRainInfo } from '../data/types'
import { SafeLink } from './SafeLink'

export interface RainTabProps {
  info: BasinRainInfo | null
}

function Metric({ label, value }: { label: string; value: string }) {
  return (
    <div className="rain-metric">
      <span className="rain-metric-label">{label}</span>
      <span className="rain-metric-value">{value}</span>
    </div>
  )
}

export function RainTab({ info }: RainTabProps) {
  if (!info || info.basins.length === 0) {
    return (
      <p className="empty-note">
        Sin dato de lluvia en cuencas. Consultá DMH e Itaipú.
      </p>
    )
  }
  const proxyCount = info.basins[0]?.points.length ?? 0
  return (
    <div className="rain-tab">
      <p className="tab-lead">Open-Meteo · modelado {formatDateTime(info.modeledAt)}</p>
      <p className="tab-lead">
        Promedio de {proxyCount} puntos proxy · no es observación oficial ni alerta
      </p>
      <div className="rain-basins">
        {info.basins.map((basin) => (
          <article className="rain-basin" key={basin.id}>
            <p className="rain-basin-name">{basin.name}</p>
            <div className="rain-metrics">
              <Metric label="7 DÍAS" value={formatMm(basinAverageLastDays(basin, 7))} />
              <Metric label="14 DÍAS" value={formatMm(basinAverageLastDays(basin, 14))} />
              <Metric label="30 DÍAS" value={formatMm(basinAverageLastDays(basin, 30))} />
            </div>
          </article>
        ))}
      </div>
      <div className="compact-link-list">
        {info.officialLinks.map((link) => (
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
    </div>
  )
}

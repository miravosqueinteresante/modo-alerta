import { basinAverageLastDays, formatDateTime, formatMm } from '../data/formatters'
import type { BasinRainInfo } from '../data/types'
import { HudPanel } from './HudPanel'

export interface BasinRainPanelProps {
  info: BasinRainInfo | null
}

export function BasinRainPanel({ info }: BasinRainPanelProps) {
  return (
    <HudPanel label="LLUVIA//CUENCAS" accent="cyan">
      {!info || info.basins.length === 0 ? (
        <p className="empty-note">
          Sin dato de lluvia en cuencas. Consultá DMH e Itaipú.
        </p>
      ) : (
        <>
          <p className="basin-source">
            Modelado {formatDateTime(info.modeledAt)} · Open-Meteo · no es observación oficial
            ni alerta
          </p>
          {info.basins.map((basin) => (
            <div className="basin-card" key={basin.id}>
              <p className="basin-name">{basin.name}</p>
              <p className="basin-values">
                7 días: {formatMm(basinAverageLastDays(basin, 7))} · 14 días:{' '}
                {formatMm(basinAverageLastDays(basin, 14))} · 30 días:{' '}
                {formatMm(basinAverageLastDays(basin, 30))}
              </p>
            </div>
          ))}
        </>
      )}
    </HudPanel>
  )
}

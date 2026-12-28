import { formatLevel, thresholdRelation } from '../data/formatters'
import type { RiverThresholds } from '../data/types'
import { useLargeText } from './useLargeText'

export interface ThresholdsBlockProps {
  levelM: number | null
  thresholds: RiverThresholds | null
  officialStation: boolean
}

export function ThresholdsBlock({ levelM, thresholds, officialStation }: ThresholdsBlockProps) {
  const largeText = useLargeText()
  if (!thresholds) {
    return (
      <p className="thresholds-note">
        {officialStation
          ? 'Sin dato de umbrales oficiales (SIAGUAPY).'
          : 'Sin umbrales oficiales publicados para esta estación.'}
      </p>
    )
  }
  const rows: Array<[string, number | null]> = [
    ['ALERTA', thresholds.alertaM],
    ['CRÍTICO', thresholds.criticoM],
    ['DESASTRE', thresholds.desastreM],
  ]
  let currentBand: string | null = null
  if (levelM != null) {
    if (thresholds.desastreM != null && levelM >= thresholds.desastreM) currentBand = 'DESASTRE'
    else if (thresholds.criticoM != null && levelM >= thresholds.criticoM) currentBand = 'CRÍTICO'
    else if (thresholds.alertaM != null && levelM >= thresholds.alertaM) currentBand = 'ALERTA'
    else currentBand = 'NORMAL'
  }
  return (
    <div className={`thresholds-block${largeText ? ' is-stacked' : ''}`}>
      <p className="section-kicker">UMBRALES OFICIALES (SIAGUAPY)</p>
      {currentBand && <p className="thresholds-band">BANDA ACTUAL: {currentBand}</p>}
      <div className="threshold-grid">
        {rows.map(([name, value]) => {
          const active = name === currentBand
          return (
            <div
              key={name}
              className={`threshold-tile${active ? ' is-active' : ''}`}
              data-active={active ? 'true' : 'false'}
            >
              <span className="threshold-name">{name}</span>
              <span className="threshold-value">{formatLevel(value)}</span>
              <span className="threshold-relation">{thresholdRelation(levelM, value)}</span>
            </div>
          )
        })}
      </div>
    </div>
  )
}

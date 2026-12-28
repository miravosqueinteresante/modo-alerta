import {
  formatDateFull,
  formatMeterRange,
  formatPeakWindow,
  formatUncertainty,
  isOfficialForecastExpired,
} from '../data/formatters'
import type { ForecastInfo } from '../data/types'
import { HudPanel } from './HudPanel'
import { SafeLink } from './SafeLink'

export interface ForecastPanelProps {
  forecast: ForecastInfo | null
  locationId: string
  nowMs: number
}

export function ForecastPanel({ forecast, locationId, nowMs }: ForecastPanelProps) {
  if (!forecast) return null
  if (isOfficialForecastExpired(forecast, nowMs)) {
    return (
      <HudPanel label="PRONÓSTICO//DMH" accent="cyan">
        <p className="forecast-title">Sin pronóstico oficial vigente — consultá DMH.</p>
        {forecast.fuenteUrl && (
          <SafeLink url={forecast.fuenteUrl} kind="https" className="text-link">
            Ver pronóstico oficial
          </SafeLink>
        )}
      </HudPanel>
    )
  }
  const station = forecast.estaciones.find((item) => item.locationId === locationId)
  if (!station) return null
  const peak = formatPeakWindow(station.picoDesde, station.picoHasta)
  const uncertainty = formatUncertainty(station.incertidumbreM)
  const detail = [
    peak ? `Pico ${peak}` : null,
    uncertainty,
    `Emitido ${formatDateFull(forecast.emitidoEn)}`,
  ]
    .filter(Boolean)
    .join(' · ')
  return (
    <HudPanel label="PRONÓSTICO//DMH" accent="cyan">
      <p className="forecast-title">
        DMH proyecta {formatMeterRange(station.minM, station.maxM)}
      </p>
      <p className="forecast-detail">{detail}</p>
      <p className="forecast-note">
        Pronóstico oficial de DMH. No es una alerta ni pronóstico propio.
      </p>
      {forecast.fuenteUrl && (
        <SafeLink url={forecast.fuenteUrl} kind="https" className="text-link">
          Ver pronóstico oficial
        </SafeLink>
      )}
    </HudPanel>
  )
}

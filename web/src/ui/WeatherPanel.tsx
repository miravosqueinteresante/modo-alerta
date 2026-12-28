import {
  formatDateTime,
  formatMm,
  formatPercent,
  formatTemp,
  formatWind,
  isForecastExpired,
  rainNext24h,
  rainNext3h,
  rainNowLabel,
  rainProbabilityNext24h,
  rainProbabilityNext3h,
  tempMax24h,
  tempMin24h,
  weatherConditionLabel,
} from '../data/formatters'
import type { WeatherInfo } from '../data/types'
import { HudPanel } from './HudPanel'
import { useLargeText } from './useLargeText'

export interface WeatherPanelProps {
  weather: WeatherInfo | null
  nowMs: number
}

function BarMetric({
  label,
  value,
  fraction,
}: {
  label: string
  value: string
  fraction: number
}) {
  const width = Math.max(0, Math.min(1, fraction)) * 100
  return (
    <div className="bar-metric">
      <div className="metric-row">
        <span className="metric-label">{label}</span>
        <span className="metric-value">{value}</span>
      </div>
      <div className="bar-track" aria-hidden="true">
        <div className="bar-fill" style={{ width: `${width}%` }} />
      </div>
    </div>
  )
}

function MetricCell({ label, value }: { label: string; value: string }) {
  return (
    <div className="metric-cell">
      <span className="metric-label">{label}</span>
      <span className="metric-value">{value}</span>
    </div>
  )
}

export function WeatherPanel({ weather, nowMs }: WeatherPanelProps) {
  const stacked = useLargeText()
  return (
    <HudPanel label="CLIMA//OPEN-METEO" index="02" accent="cyan">
      {!weather ? (
        <p className="empty-value">SIN DATO</p>
      ) : (
        <>
          <div className="weather-top">
            <p className="weather-temp">{formatTemp(weather.temperatureC)}</p>
            <div className="weather-condition">
              <p className="weather-condition-label">
                {weatherConditionLabel(weather).toUpperCase()}
              </p>
              {rainNowLabel(weather) && (
                <p className="weather-rain-now">
                  <span
                    className={`weather-rain-dot${(weather.precipitationMm ?? 0) > 0.05 ? ' is-raining' : ''}`}
                    aria-hidden="true"
                  />
                  {rainNowLabel(weather)}
                </p>
              )}
            </div>
          </div>
          {isForecastExpired(weather, nowMs) && (
            <p className="weather-expired">PRONÓSTICO VENCIDO</p>
          )}
          <div className={`metric-grid${stacked ? ' is-stacked' : ''}`}>
            <BarMetric
              label="HUMEDAD"
              value={formatPercent(weather.relativeHumidityPct)}
              fraction={(weather.relativeHumidityPct ?? 0) / 100}
            />
            <BarMetric
              label="NUBOSIDAD"
              value={formatPercent(weather.cloudCoverPct)}
              fraction={(weather.cloudCoverPct ?? 0) / 100}
            />
          </div>
          <div className={`metric-grid${stacked ? ' is-stacked' : ''}`}>
            <BarMetric
              label="PROB. LLUVIA 3H"
              value={formatPercent(rainProbabilityNext3h(weather, nowMs))}
              fraction={(rainProbabilityNext3h(weather, nowMs) ?? 0) / 100}
            />
            <BarMetric
              label="PROB. LLUVIA 24H"
              value={formatPercent(rainProbabilityNext24h(weather, nowMs))}
              fraction={(rainProbabilityNext24h(weather, nowMs) ?? 0) / 100}
            />
          </div>
          <div className={`metric-grid${stacked ? ' is-stacked' : ''}`}>
            <BarMetric
              label="LLUVIA 3 H"
              value={formatMm(rainNext3h(weather, nowMs))}
              fraction={(rainNext3h(weather, nowMs) ?? 0) / 50}
            />
            <BarMetric
              label="LLUVIA 24 H"
              value={formatMm(rainNext24h(weather, nowMs))}
              fraction={(rainNext24h(weather, nowMs) ?? 0) / 80}
            />
          </div>
          <div className={`metric-grid${stacked ? ' is-stacked' : ''}`}>
            <MetricCell label="MÁX" value={formatTemp(tempMax24h(weather, nowMs))} />
            <MetricCell label="MÍN" value={formatTemp(tempMin24h(weather, nowMs))} />
          </div>
          <div className={`metric-grid${stacked ? ' is-stacked' : ''}`}>
            <MetricCell
              label="SENSACIÓN"
              value={formatTemp(weather.apparentTemperatureC)}
            />
            <MetricCell label="VIENTO" value={formatWind(weather.windSpeedKmh)} />
          </div>
          <p className="weather-source">
            MODELADO {formatDateTime(weather.modeledAt)} · OPEN-METEO
          </p>
        </>
      )}
    </HudPanel>
  )
}

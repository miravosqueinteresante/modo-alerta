import { formatDateFull, formatLevel } from '../data/formatters'
import type { RiverInfo } from '../data/types'
import { buildChartModel, describeChart } from './chartModel'

export interface RiverChartProps {
  river: RiverInfo | null
}

const W = 340
const H = 150
const LEFT = 46
const RIGHT = 18
const TOP = 16
const BOTTOM = 34

export function RiverChart({ river }: RiverChartProps) {
  const model = river ? buildChartModel(river) : null
  if (!model) {
    return <p className="chart-empty">SIN HITOS HISTÓRICOS</p>
  }
  const station = river?.station?.trim() || 'Estación'
  const description = describeChart(station, model)
  const plotW = W - LEFT - RIGHT
  const plotH = H - TOP - BOTTOM
  const yFor = (value: number) =>
    TOP + ((model.yMax - value) / (model.yMax - model.yMin)) * plotH
  const count = model.trendPoints.length
  const xFor = (index: number) =>
    count <= 1 ? W - RIGHT : LEFT + (index / (count - 1)) * plotW
  const polyline = model.trendPoints
    .map((point, index) => `${xFor(index).toFixed(1)},${yFor(point.valueM).toFixed(1)}`)
    .join(' ')
  const actual = model.points.find((point) => point.isCurrent) ?? null
  const maxCard = actual?.record
    ? {
        title: actual.label,
        valueM: actual.valueM,
        observedAt: actual.observedAt,
      }
    : model.historicalMax
      ? {
          title: 'MÁX HISTÓRICO',
          valueM: model.historicalMax.valueM,
          observedAt: model.historicalMax.observedAt,
        }
      : null

  return (
    <div className="river-chart">
      <p className="section-kicker">EVOLUCIÓN 24 H</p>
      <svg
        className="chart-svg"
        role="img"
        aria-label={description}
        viewBox={`0 0 ${W} ${H}`}
        preserveAspectRatio="none"
      >
        <title>{description}</title>
        <line x1={LEFT} y1={TOP} x2={W - RIGHT} y2={TOP} className="chart-grid-line" />
        <line
          x1={LEFT}
          y1={TOP + plotH / 2}
          x2={W - RIGHT}
          y2={TOP + plotH / 2}
          className="chart-grid-line"
        />
        <line
          x1={LEFT}
          y1={TOP + plotH}
          x2={W - RIGHT}
          y2={TOP + plotH}
          className="chart-grid-line"
        />
        <text x={4} y={TOP + 5} className="chart-axis-label">
          {formatLevel(model.yMax)}
        </text>
        <text x={4} y={TOP + plotH + 4} className="chart-axis-label">
          {formatLevel(model.yMin)}
        </text>
        {model.trendPoints.length > 1 && (
          <polyline points={polyline} className="chart-line" fill="none" />
        )}
        {model.trendPoints.map((point, index) => (
          <circle
            key={point.kind}
            cx={xFor(index)}
            cy={yFor(point.valueM)}
            r={point.isCurrent ? 6 : 4}
            className={`chart-point${point.isCurrent ? ' is-current' : ''}`}
          />
        ))}
      </svg>
      <div className="chart-legend">
        {model.trendPoints.map((point) => (
          <span key={point.kind}>
            {point.label} · {point.dateLabel}
          </span>
        ))}
      </div>
      {model.trendPoints.some((point) => point.isDerived) && (
        <p className="chart-footnote">* AYER derivado de la variación de 24 h (DMH).</p>
      )}
      <p className="section-kicker chart-refs-title">REFERENCIAS HISTÓRICAS</p>
      <div className="chart-refs">
        {model.historicalMin && (
          <div className="chart-ref-card">
            <span className="ref-title">MÍN HISTÓRICO</span>
            <span className="ref-value">{formatLevel(model.historicalMin.valueM)}</span>
            <span className="ref-date">{formatDateFull(model.historicalMin.observedAt)}</span>
          </div>
        )}
        {maxCard && (
          <div className={`chart-ref-card${actual?.record ? ' is-highlight' : ''}`}>
            <span className="ref-title">{maxCard.title}</span>
            <span className="ref-value">{formatLevel(maxCard.valueM)}</span>
            <span className="ref-date">{formatDateFull(maxCard.observedAt)}</span>
          </div>
        )}
      </div>
    </div>
  )
}

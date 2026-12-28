import { formatLevel } from '../data/formatters'
import type { MilestoneKind, RiverInfo, RiverMilestone } from '../data/types'

export type ChartKind = MilestoneKind

export interface ChartPoint {
  kind: ChartKind
  valueM: number
  observedAt: string
  dateLabel: string
  label: string
  isCurrent: boolean
  isDerived: boolean
  record: string | null
}

export interface ChartModel {
  points: ChartPoint[]
  trendPoints: ChartPoint[]
  historicalMin: ChartPoint | null
  historicalMax: ChartPoint | null
  yMin: number
  yMax: number
  rangeM: number
}

const KIND_ORDER: Record<ChartKind, number> = {
  min_historico: 0,
  ayer: 1,
  actual: 2,
  max_historico: 3,
}
const ALLOWED_RECORDS = new Set(['max_equal', 'new_max'])
const MIN_TREND_SPAN_M = 0.4

function parseLocalDate(value: string | null | undefined): string | null {
  if (!value) return null
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value)
  if (!match) return null
  const year = Number(match[1])
  const month = Number(match[2])
  const day = Number(match[3])
  if (month < 1 || month > 12 || day < 1 || day > 31) return null
  const date = new Date(Date.UTC(year, month - 1, day))
  if (
    date.getUTCFullYear() !== year ||
    date.getUTCMonth() !== month - 1 ||
    date.getUTCDate() !== day
  ) {
    return null
  }
  return value
}

function dateLabel(isoDate: string): string {
  const [year, month, day] = isoDate.split('-')
  return `${day}/${month}/${year.slice(2)}`
}

function pointLabel(kind: ChartKind, record: string | null): string {
  if (kind === 'min_historico') return 'MÍN'
  if (kind === 'ayer') return 'AYER*'
  if (kind === 'max_historico') return 'MÁX'
  if (record === 'max_equal') return 'HOY = MÁX HISTÓRICO'
  if (record === 'new_max') return 'HOY = NUEVO MÁX'
  return 'HOY'
}

interface RawPoint {
  kind: ChartKind
  valueM: number
  observedAt: string
  record: string | null
}

export function buildChartModel(river: RiverInfo): ChartModel | null {
  const parsed: RawPoint[] = []
  for (const milestone of river.milestones as RiverMilestone[]) {
    const kind = milestone.kind
    if (!(kind in KIND_ORDER)) continue
    const valueM = milestone.valueM
    if (valueM == null || !Number.isFinite(valueM) || valueM < -5 || valueM > 45) continue
    const observedAt = parseLocalDate(milestone.observedAt)
    if (!observedAt) continue
    const record =
      kind === 'actual' && milestone.record != null && ALLOWED_RECORDS.has(milestone.record)
        ? milestone.record
        : null
    parsed.push({ kind, valueM, observedAt, record })
  }
  if (parsed.length === 0) {
    const level = river.level
    if (level) {
      const valueM = level.valueM
      const observedAt = parseLocalDate(level.observedAt)
      if (valueM != null && Number.isFinite(valueM) && valueM >= -5 && valueM <= 45 && observedAt) {
        parsed.push({ kind: 'actual', valueM, observedAt, record: null })
      }
    }
  }
  if (parsed.length === 0) return null

  const seen = new Set<ChartKind>()
  const deduped: RawPoint[] = []
  for (const raw of parsed) {
    if (seen.has(raw.kind)) continue
    seen.add(raw.kind)
    deduped.push(raw)
  }
  const hasRecord = deduped.some((point) => point.kind === 'actual' && point.record != null)
  const visible = hasRecord
    ? deduped.filter((point) => point.kind !== 'max_historico')
    : deduped
  const sorted = [...visible].sort(
    (a, b) => a.valueM - b.valueM || KIND_ORDER[a.kind] - KIND_ORDER[b.kind],
  )

  const points: ChartPoint[] = sorted.map((point) => ({
    kind: point.kind,
    valueM: point.valueM,
    observedAt: point.observedAt,
    dateLabel: dateLabel(point.observedAt),
    label: pointLabel(point.kind, point.record),
    isCurrent: point.kind === 'actual',
    isDerived: point.kind === 'ayer',
    record: point.record,
  }))

  const ayer = points.find((point) => point.kind === 'ayer')
  const actual = points.find((point) => point.kind === 'actual')
  const trendPoints =
    ayer && actual
      ? [ayer, actual]
      : actual
        ? [actual]
        : [...points].sort((a, b) => a.observedAt.localeCompare(b.observedAt))

  const values = trendPoints.map((point) => point.valueM)
  const trendMin = Math.min(...values)
  const trendMax = Math.max(...values)
  const span = Math.max(trendMax - trendMin, MIN_TREND_SPAN_M)
  const center = (trendMax + trendMin) / 2
  const margin = span * 0.15
  const yMin = center - span / 2 - margin
  const yMax = center + span / 2 + margin

  return {
    points,
    trendPoints,
    historicalMin: points.find((point) => point.kind === 'min_historico') ?? null,
    historicalMax: points.find((point) => point.kind === 'max_historico') ?? null,
    yMin,
    yMax,
    rangeM: yMax - yMin,
  }
}

export function describeChart(locationName: string, model: ChartModel): string {
  const trend = model.trendPoints
    .map((point) => {
      const derived = point.isDerived ? ', derivado de variación 24 h' : ''
      return `${point.label} ${formatLevel(point.valueM)} (${point.dateLabel})${derived}`
    })
    .join('; ')
  const references: string[] = []
  if (model.historicalMax) {
    references.push(
      `MÁX histórico ${formatLevel(model.historicalMax.valueM)} (${model.historicalMax.dateLabel})`,
    )
  }
  if (model.historicalMin) {
    references.push(
      `MÍN histórico ${formatLevel(model.historicalMin.valueM)} (${model.historicalMin.dateLabel})`,
    )
  }
  const base = `Evolución de ${locationName}: ${trend}`
  return references.length > 0 ? `${base}. Referencias: ${references.join('; ')}` : base
}

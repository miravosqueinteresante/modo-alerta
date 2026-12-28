import {
  formatDate,
  formatLevel,
  formatTrend,
  statusLabel,
  trendArrow,
} from '../data/formatters'
import type { CrisisInfo, LocationSnapshot } from '../data/types'
import { ForecastPanel } from './ForecastPanel'
import { HudPanel } from './HudPanel'
import { RiverChart } from './RiverChart'
import { ThresholdsBlock } from './ThresholdsBlock'

export interface RiverHeroPanelProps {
  location: LocationSnapshot
  generatedAt: string | null
  crisis: CrisisInfo | null
  nowMs: number
}

const OFFICIAL_STATIONS = new Set(['asuncion', 'concepcion', 'villeta', 'pilar'])

function riverDisplayName(location: LocationSnapshot): string {
  if (location.riverName?.trim()) return location.riverName.trim()
  return location.id === 'encarnacion' || location.id === 'ciudad_del_este'
    ? 'Río Paraná'
    : 'Río Paraguay'
}

function asuncionLocalDate(iso: string | null): string | null {
  if (!iso) return null
  const millis = Date.parse(iso)
  if (Number.isNaN(millis)) return null
  const parts = new Intl.DateTimeFormat('en-US', {
    timeZone: 'America/Asuncion',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(new Date(millis))
  const map: Record<string, string> = {}
  for (const part of parts) {
    if (part.type !== 'literal') map[part.type] = part.value
  }
  return map.year && map.month && map.day ? `${map.year}-${map.month}-${map.day}` : null
}

function lagSuffix(observedAt: string | null, generatedAt: string | null): string {
  if (!observedAt || !/^\d{4}-\d{2}-\d{2}$/.test(observedAt)) return ''
  const generated = asuncionLocalDate(generatedAt)
  if (!generated) return ''
  const days = Math.round(
    (Date.parse(`${generated}T00:00:00Z`) - Date.parse(`${observedAt}T00:00:00Z`)) / 86_400_000,
  )
  if (days <= 0) return ''
  return days === 1 ? ' · 1 DÍA DE REZAGO' : ` · ${days} DÍAS DE REZAGO`
}

function statusColorClass(status: string | null | undefined): string {
  switch (status) {
    case 'normal':
      return 'status-normal'
    case 'alerta':
      return 'status-alerta'
    case 'critico':
      return 'status-critico'
    case 'desastre':
      return 'status-desastre'
    default:
      return 'status-muted'
  }
}

export function RiverHeroPanel({ location, generatedAt, crisis, nowMs }: RiverHeroPanelProps) {
  const river = location.river
  const level = river?.level ?? null
  const trend = river?.trend ?? null
  const warning = level?.status === 'critico' || level?.status === 'desastre'
  const withoutOfficialStatus = level != null && level.source !== 'SIAGUAPY'
  const riverName = riverDisplayName(location)
  const statusText = level
    ? withoutOfficialStatus
      ? 'SIN CLASIFICACIÓN DE ALERTA'
      : statusLabel(level.status).toUpperCase()
    : 'SIN DATO'
  const statusAria = withoutOfficialStatus
    ? 'Sin clasificación de alerta'
    : statusLabel(level?.status)

  return (
    <HudPanel label="SYS//RÍO" index="01" accent="orange" warning={warning}>
      <p className="river-name">{riverName.toUpperCase()}</p>
      <h3 className="station-name">{(river?.station ?? location.name).toUpperCase()}</h3>
      <div
        className={`status-chip ${statusColorClass(level?.status)}${withoutOfficialStatus ? ' is-unknown' : ''}`}
        role="status"
        aria-label={`Indicador de estado ${statusAria}`}
      >
        <span className="status-chip-dot" aria-hidden="true" />
        <span>{statusText}</span>
      </div>
      {!river ? (
        <p className="river-empty">SIN DATO</p>
      ) : (
        <>
          <p className="river-level">{formatLevel(level?.valueM ?? null)}</p>
          <p className="river-trend">
            {trendArrow(trend?.changeCm)} {formatTrend(trend?.changeCm ?? null)} / 24 H
          </p>
          <ForecastPanel
            forecast={crisis?.forecast ?? null}
            locationId={location.id}
            nowMs={nowMs}
          />
          <ThresholdsBlock
            levelM={level?.valueM ?? null}
            thresholds={river.thresholds}
            officialStation={OFFICIAL_STATIONS.has(location.id)}
          />
          <RiverChart river={river} />
          <div className="river-sources">
            <p>
              NIVEL: {level?.source?.toUpperCase() ?? 'SIN DATO'} · {formatDate(level?.observedAt)}
              {lagSuffix(level?.observedAt ?? null, generatedAt)}
            </p>
            <p>
              TENDENCIA: {trend?.source?.toUpperCase() ?? 'SIN DATO'} ·{' '}
              {formatDate(trend?.observedAt)}
              {lagSuffix(trend?.observedAt ?? null, generatedAt)}
            </p>
            {withoutOfficialStatus && (
              <>
                <p>Nivel y tendencia oficiales: DMH/SEN.</p>
                <p>
                  SIAGUAPY no publica clasificación de alerta para el {riverName}.
                </p>
              </>
            )}
          </div>
        </>
      )}
    </HudPanel>
  )
}

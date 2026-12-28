import { useEffect, useRef, useState } from 'preact/hooks'
import {
  formatDate,
  formatMeterRange,
  formatPeakWindow,
  formatUncertainty,
  isOfficialForecastExpired,
} from '../data/formatters'
import type { CrisisInfo, ForecastInfo, LocationSnapshot } from '../data/types'
import { AlertsTab } from './AlertsTab'
import { ContactsTab } from './ContactsTab'
import { GuideTab } from './GuideTab'
import { RainTab } from './RainTab'
import { RoutesTab } from './RoutesTab'
import { SafeLink } from './SafeLink'
import { SheltersTab } from './SheltersTab'
import { useLargeText } from './useLargeText'

export interface CrisisHubProps {
  crisis: CrisisInfo | null
  location: LocationSnapshot | null
  nowMs: number
  onBack: () => void
}

type CrisisTabId = 'shelters' | 'guide' | 'routes' | 'alerts' | 'rain' | 'contacts'

const TABS: Array<{ id: CrisisTabId; label: string }> = [
  { id: 'shelters', label: 'ALBERGUES' },
  { id: 'guide', label: 'QUÉ HACER' },
  { id: 'routes', label: 'RUTAS' },
  { id: 'alerts', label: 'ALERTAS' },
  { id: 'rain', label: 'LLUVIA' },
  { id: 'contacts', label: 'TELÉFONOS' },
]

function ForecastCompactRow({
  forecast,
  locationId,
  nowMs,
}: {
  forecast: ForecastInfo | null
  locationId: string | null
  nowMs: number
}) {
  if (!forecast) return null
  if (isOfficialForecastExpired(forecast, nowMs)) {
    if (!forecast.fuenteUrl) return null
    return (
      <SafeLink url={forecast.fuenteUrl} kind="https" className="crisis-forecast-row">
        <span className="crisis-forecast-copy">
          <span className="crisis-forecast-title">Sin pronóstico DMH vigente · consultá DMH</span>
        </span>
        <span className="compact-action">VER</span>
      </SafeLink>
    )
  }
  const station = forecast.estaciones.find((item) => item.locationId === locationId)
  if (!station || !forecast.fuenteUrl) return null
  const peak = formatPeakWindow(station.picoDesde, station.picoHasta)
  const detail = [
    peak ? `Pico ${peak}` : null,
    formatUncertainty(station.incertidumbreM),
    `emitido ${formatDate(forecast.emitidoEn)}`,
  ]
    .filter(Boolean)
    .join(' · ')

  return (
    <SafeLink
      url={forecast.fuenteUrl}
      kind="https"
      className="crisis-forecast-row"
      ariaLabel="Ver pronóstico oficial de DMH"
    >
      <span className="crisis-forecast-copy">
        <span className="crisis-forecast-title">
          DMH · {formatMeterRange(station.minM, station.maxM)}
        </span>
        <span className="crisis-forecast-detail">{detail}</span>
      </span>
      <span className="compact-action">VER</span>
    </SafeLink>
  )
}

export function CrisisHub({ crisis, location, nowMs, onBack }: CrisisHubProps) {
  const [selected, setSelected] = useState<CrisisTabId>('shelters')
  const largeText = useLargeText()
  const panelRef = useRef<HTMLDivElement>(null)
  const didMountRef = useRef(false)
  const hasAviso = crisis?.officialAlerts?.dmhAviso != null

  useEffect(() => {
    if (!didMountRef.current) {
      didMountRef.current = true
      return
    }
    panelRef.current?.scrollIntoView?.({ block: 'start' })
  }, [selected])

  const moveTab = (current: CrisisTabId, key: string) => {
    const currentIndex = TABS.findIndex((tab) => tab.id === current)
    let nextIndex = currentIndex
    if (key === 'ArrowRight') nextIndex = (currentIndex + 1) % TABS.length
    else if (key === 'ArrowLeft') nextIndex = (currentIndex - 1 + TABS.length) % TABS.length
    else if (key === 'Home') nextIndex = 0
    else if (key === 'End') nextIndex = TABS.length - 1
    else return
    const next = TABS[nextIndex]
    setSelected(next.id)
    const element = document.getElementById(`crisis-tab-${next.id}`)
    element?.focus()
  }

  return (
    <section className="crisis-hub" aria-labelledby="crisis-title">
      <div className="screen-head">
        <h2 id="crisis-title" className="screen-title">
          CENTRO DE CRISIS
        </h2>
        <button type="button" className="btn btn-outline" onClick={onBack}>
          VOLVER
        </button>
      </div>
      <div
        className={`crisis-tabs${largeText ? ' is-scroll' : ''}`}
        role="tablist"
        aria-label="Secciones del centro de crisis"
      >
        {TABS.map((tab) => {
          const active = tab.id === selected
          const alertDot = tab.id === 'alerts' && hasAviso
          const name = `Sección ${tab.label}${active ? ', seleccionada' : ''}${
            alertDot ? ', aviso vigente' : ''
          }`
          return (
            <button
              key={tab.id}
              id={`crisis-tab-${tab.id}`}
              type="button"
              role="tab"
              aria-selected={active}
              aria-controls={`crisis-panel-${tab.id}`}
              aria-label={name}
              tabIndex={active ? 0 : -1}
              className={`crisis-tab${active ? ' is-active' : ''}`}
              onClick={() => setSelected(tab.id)}
              onKeyDown={(event) => moveTab(tab.id, event.key)}
            >
              {active && <span className="tab-dot" aria-hidden="true" />}
              <span>{tab.label}</span>
              {alertDot && <span className="alert-dot" aria-hidden="true" />}
            </button>
          )
        })}
      </div>
      <div
        className="crisis-panel"
        role="tabpanel"
        id={`crisis-panel-${selected}`}
        aria-labelledby={`crisis-tab-${selected}`}
        ref={panelRef}
      >
        <ForecastCompactRow
          forecast={crisis?.forecast ?? null}
          locationId={location?.id ?? null}
          nowMs={nowMs}
        />
        {selected === 'shelters' && (
          <SheltersTab
            shelters={crisis?.shelters ?? null}
            locationId={location?.id ?? null}
            locationName={location?.name ?? null}
            nowMs={nowMs}
          />
        )}
        {selected === 'guide' && <GuideTab guidance={crisis?.guidance ?? null} />}
        {selected === 'routes' && (
          <RoutesTab section={crisis?.roadsServices ?? null} nowMs={nowMs} />
        )}
        {selected === 'alerts' && <AlertsTab alerts={crisis?.officialAlerts ?? null} />}
        {selected === 'rain' && <RainTab info={crisis?.basinRain ?? null} />}
        {selected === 'contacts' && (
          <ContactsTab
            contacts={crisis?.emergencyContacts ?? null}
            locationId={location?.id ?? null}
            locationName={location?.name ?? null}
          />
        )}
      </div>
    </section>
  )
}

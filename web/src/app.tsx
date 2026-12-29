import { useCallback, useEffect, useRef, useState } from 'preact/hooks'
import {
  SnapshotRepository,
  createBrowserRepository,
  type LoadedSnapshot,
} from './data/repository'
import { dataChipState } from './data/status'
import { BasinRainPanel } from './ui/BasinRainPanel'
import { CrisisHub } from './ui/CrisisHub'
import { CrisisQuickRow } from './ui/CrisisQuickRow'
import { EmergencyStrip } from './ui/EmergencyStrip'
import { Header } from './ui/Header'
import { LocationTabs } from './ui/LocationTabs'
import { NewsPanel } from './ui/NewsPanel'
import { NewsScreen } from './ui/NewsScreen'
import { RiverHeroPanel } from './ui/RiverHeroPanel'
import { SourcesDialog } from './ui/SourcesDialog'
import { SourceFooter } from './ui/SourceFooter'
import { StatusBanner } from './ui/StatusBanner'
import { WeatherPanel } from './ui/WeatherPanel'

export interface AppProps {
  repository?: SnapshotRepository
  now?: () => number
}

const LOCATION_KEY = 'modo-alerta.location'
const BOOT_ERROR = 'No se pudo cargar el snapshot'

interface BootResult {
  loaded: LoadedSnapshot | null
  error: string | null
}

export function App({ repository, now = Date.now }: AppProps) {
  const nowRef = useRef(now)
  nowRef.current = now
  const repositoryRef = useRef<SnapshotRepository | null>(null)
  if (!repositoryRef.current) {
    repositoryRef.current = repository ?? createBrowserRepository(now)
  }
  const repo = repositoryRef.current

  const bootRef = useRef<BootResult | null>(null)
  if (!bootRef.current) {
    try {
      bootRef.current = { loaded: repo.bootstrap(nowRef.current()), error: null }
    } catch {
      bootRef.current = { loaded: null, error: BOOT_ERROR }
    }
  }

  const [loaded, setLoaded] = useState<LoadedSnapshot | null>(bootRef.current.loaded)
  const [fatalError, setFatalError] = useState<string | null>(bootRef.current.error)
  const [isRefreshing, setIsRefreshing] = useState(false)
  const [refreshError, setRefreshError] = useState<string | null>(null)
  const [selectedId, setSelectedId] = useState(() => {
    const ids = bootRef.current?.loaded?.snapshot.locations.map((l) => l.id) ?? []
    let saved: string | null = null
    try {
      saved = window.localStorage.getItem(LOCATION_KEY)
    } catch {
      saved = null
    }
    return saved && ids.includes(saved) ? saved : (ids[0] ?? '')
  })
  const [showSources, setShowSources] = useState(false)
  const [showNews, setShowNews] = useState(false)
  const [showCrisis, setShowCrisis] = useState(false)
  const overlayRef = useRef(false)
  const loadedRef = useRef<LoadedSnapshot | null>(loaded)
  loadedRef.current = loaded
  const mountedRef = useRef(true)

  useEffect(() => {
    mountedRef.current = true
    return () => {
      mountedRef.current = false
    }
  }, [])

  const refresh = useCallback(async () => {
    const current = loadedRef.current
    if (!current) return
    setIsRefreshing(true)
    setRefreshError(null)
    try {
      const next = await repo.refresh(current, nowRef.current())
      if (!mountedRef.current) return
      loadedRef.current = next
      setLoaded(next)
      setFatalError(null)
    } catch {
      if (!mountedRef.current) return
      setRefreshError('No se pudo actualizar')
    } finally {
      if (mountedRef.current) setIsRefreshing(false)
    }
  }, [repo])

  useEffect(() => {
    if (bootRef.current?.loaded) void refresh()
  }, [refresh])

  useEffect(() => {
    const onOnline = () => {
      if (loadedRef.current && loadedRef.current.origin !== 'remote') void refresh()
    }
    window.addEventListener('online', onOnline)
    return () => window.removeEventListener('online', onOnline)
  }, [refresh])

  const pushOverlayState = () => {
    if (overlayRef.current) return
    overlayRef.current = true
    try {
      window.history.pushState(
        { ...(window.history.state ?? {}), modoAlertaOverlay: true },
        '',
      )
    } catch {
      // Sin History API: el overlay igual se abre/cierra por estado.
    }
  }

  const closeOverlays = useCallback((goBack: boolean) => {
    overlayRef.current = false
    setShowSources(false)
    setShowNews(false)
    setShowCrisis(false)
    if (goBack) {
      try {
        if (window.history.state && window.history.state.modoAlertaOverlay) {
          window.history.back()
        }
      } catch {
        // Ignorar errores de historial.
      }
    }
  }, [])

  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape' && overlayRef.current) {
        event.preventDefault()
        closeOverlays(true)
      }
    }
    const onPopState = () => {
      overlayRef.current = false
      setShowSources(false)
      setShowNews(false)
      setShowCrisis(false)
    }
    window.addEventListener('keydown', onKeyDown)
    window.addEventListener('popstate', onPopState)
    return () => {
      window.removeEventListener('keydown', onKeyDown)
      window.removeEventListener('popstate', onPopState)
    }
  }, [closeOverlays])

  const openSources = () => {
    pushOverlayState()
    setShowSources(true)
  }

  const openNews = () => {
    pushOverlayState()
    setShowNews(true)
  }

  const openCrisis = () => {
    pushOverlayState()
    setShowCrisis(true)
  }

  const retry = () => {
    try {
      const next = repo.bootstrap(nowRef.current())
      loadedRef.current = next
      setLoaded(next)
      setFatalError(null)
      setRefreshError(null)
      void refresh()
    } catch {
      setFatalError(BOOT_ERROR)
    }
  }

  const selectLocation = (id: string) => {
    setSelectedId(id)
    try {
      window.localStorage.setItem(LOCATION_KEY, id)
    } catch {
      // Sin localStorage: la selección vive solo en memoria.
    }
  }

  const selectedLocation =
    loaded?.snapshot.locations.find((location) => location.id === selectedId) ??
    loaded?.snapshot.locations[0] ??
    null
  const ageMillis = loaded ? Math.max(0, nowRef.current() - loaded.generatedAtMs) : null
  const chipState = dataChipState(loaded?.origin ?? null, ageMillis, isRefreshing)

  return (
    <div className="app-shell">
      <EmergencyStrip />
      {fatalError && !loaded ? (
        <main className="page-content error-panel">
          <p className="error-title">SIN ENLACE</p>
          <p>{fatalError}</p>
          <button type="button" className="btn btn-primary" onClick={retry}>
            REINTENTAR
          </button>
        </main>
      ) : (
        <main className="page-content">
          {showNews && loaded ? (
            <NewsScreen
              items={loaded.snapshot.news?.items ?? []}
              nowMs={nowRef.current()}
              onBack={() => closeOverlays(true)}
            />
          ) : showCrisis && loaded ? (
            <CrisisHub
              crisis={loaded.snapshot.crisis}
              location={selectedLocation}
              nowMs={nowRef.current()}
              onBack={() => closeOverlays(true)}
              initialTab="alerts"
            />
          ) : (
            <>
              <Header chipState={chipState} onShowSources={openSources} />
              {loaded && selectedLocation ? (
                <>
                  <LocationTabs
                    locations={loaded.snapshot.locations}
                    selectedId={selectedLocation.id}
                    onSelect={selectLocation}
                  />
                  <CrisisQuickRow
                    alerts={loaded.snapshot.crisis?.officialAlerts ?? null}
                    onOpen={openCrisis}
                  />
                  <div className="home-grid">
                    <RiverHeroPanel
                      location={selectedLocation}
                      generatedAt={loaded.snapshot.generatedAt}
                      crisis={loaded.snapshot.crisis}
                      nowMs={nowRef.current()}
                    />
                    <WeatherPanel weather={selectedLocation.weather} nowMs={nowRef.current()} />
                    <BasinRainPanel info={loaded.snapshot.crisis?.basinRain ?? null} />
                    <NewsPanel
                      items={loaded.snapshot.news?.items ?? []}
                      nowMs={nowRef.current()}
                      onOpenFeed={openNews}
                    />
                  </div>
                  <StatusBanner
                    origin={loaded.origin}
                    ageMillis={ageMillis}
                    generatedAt={loaded.snapshot.generatedAt}
                    isRefreshing={isRefreshing}
                    refreshError={refreshError}
                    onRefresh={() => void refresh()}
                  />
                  <SourceFooter />
                </>
              ) : (
                <p>INICIALIZANDO SNAPSHOT…</p>
              )}
            </>
          )}
        </main>
      )}
      {showSources && <SourcesDialog onClose={() => closeOverlays(true)} />}
    </div>
  )
}

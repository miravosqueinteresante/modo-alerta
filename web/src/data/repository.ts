import { FALLBACK_SNAPSHOT_RAW } from './fallback'
import { parseSnapshot } from './parser'
import type { SnapshotOrigin } from './status'
import type { Snapshot } from './types'

export type { SnapshotOrigin } from './status'

export const SNAPSHOT_CACHE_KEY = 'modo-alerta.snapshot.v1'
const EXPECTED_IDS = [
  'asuncion',
  'concepcion',
  'villeta',
  'pilar',
  'encarnacion',
  'ciudad_del_este',
]
const FUTURE_TOLERANCE_MS = 10 * 60 * 1000
const DEFAULT_TIMEOUT_MS = 10_000
const DEFAULT_MAX_BYTES = 2_000_000

export interface LoadedSnapshot {
  snapshot: Snapshot
  origin: SnapshotOrigin
  loadedAt: number
  generatedAtMs: number
}

export interface SnapshotStorage {
  read(): string | null
  write(raw: string): void
}

export interface RemoteFetcher {
  fetchSnapshot(nowMs: number): Promise<string>
}

export interface SnapshotRepositoryDeps {
  remote: RemoteFetcher
  storage: SnapshotStorage
  fallbackRaw: unknown
  now: () => number
}

export class SnapshotRefreshError extends Error {
  constructor(message: string) {
    super(message)
    this.name = 'SnapshotRefreshError'
  }
}

export class SnapshotUnavailableError extends Error {
  constructor(message: string) {
    super(message)
    this.name = 'SnapshotUnavailableError'
  }
}

function generatedAtMillis(snapshot: Snapshot): number | null {
  const millis = Date.parse(snapshot.generatedAt)
  return Number.isFinite(millis) ? millis : null
}

function meetsQuality(snapshot: Snapshot): boolean {
  const ids = new Set(snapshot.locations.map((location) => location.id))
  if (EXPECTED_IDS.some((id) => !ids.has(id))) return false
  const withRiver = snapshot.locations.filter((location) => location.river?.level != null).length
  const withWeather = snapshot.locations.filter(
    (location) => (location.weather?.hourly.length ?? 0) > 0,
  ).length
  return withRiver >= 4 && withWeather >= 4
}

function readStorage(storage: SnapshotStorage): string | null {
  try {
    return storage.read()
  } catch {
    return null
  }
}

function writeStorage(storage: SnapshotStorage, raw: string): void {
  try {
    storage.write(raw)
  } catch {
    // Cuota llena, modo privado o almacenamiento bloqueado: la app sigue con el snapshot en memoria.
  }
}

export class SnapshotRepository {
  private readonly remote: RemoteFetcher
  private readonly storage: SnapshotStorage
  private readonly fallbackRaw: unknown
  private readonly now: () => number

  constructor(deps: SnapshotRepositoryDeps) {
    this.remote = deps.remote
    this.storage = deps.storage
    this.fallbackRaw = deps.fallbackRaw
    this.now = deps.now
  }

  bootstrap(nowMs: number = this.now()): LoadedSnapshot {
    const cachedRaw = readStorage(this.storage)
    if (cachedRaw != null) {
      try {
        const snapshot = parseSnapshot(JSON.parse(cachedRaw))
        const generatedAtMs = generatedAtMillis(snapshot)
        if (
          generatedAtMs != null &&
          meetsQuality(snapshot) &&
          generatedAtMs <= nowMs + FUTURE_TOLERANCE_MS
        ) {
          return { snapshot, origin: 'cache', loadedAt: nowMs, generatedAtMs }
        }
      } catch {
        // Caché corrupta, de otro esquema, incompleta o futura: se ignora y se usa el respaldo.
      }
    }
    try {
      const snapshot = parseSnapshot(this.fallbackRaw)
      const generatedAtMs = generatedAtMillis(snapshot)
      if (generatedAtMs == null || !meetsQuality(snapshot)) {
        throw new Error('Respaldo embebido inválido')
      }
      return { snapshot, origin: 'bundled', loadedAt: nowMs, generatedAtMs }
    } catch {
      throw new SnapshotUnavailableError('No hay snapshot disponible')
    }
  }

  async refresh(current: LoadedSnapshot | null, nowMs: number = this.now()): Promise<LoadedSnapshot> {
    let raw: string
    try {
      raw = await this.remote.fetchSnapshot(nowMs)
    } catch (error) {
      if (error instanceof SnapshotRefreshError) throw error
      throw new SnapshotRefreshError('No se pudo descargar el snapshot')
    }
    let snapshot: Snapshot
    try {
      snapshot = parseSnapshot(JSON.parse(raw))
    } catch {
      throw new SnapshotRefreshError('Snapshot remoto inválido')
    }
    const generatedAtMs = generatedAtMillis(snapshot)
    if (generatedAtMs == null) throw new SnapshotRefreshError('generated_at inválido')
    if (generatedAtMs > nowMs + FUTURE_TOLERANCE_MS) {
      throw new SnapshotRefreshError('Snapshot remoto con fecha futura')
    }
    if (current && current.origin !== 'bundled' && generatedAtMs < current.generatedAtMs) {
      throw new SnapshotRefreshError('Snapshot remoto más antiguo que la caché')
    }
    if (!meetsQuality(snapshot)) {
      throw new SnapshotRefreshError('Snapshot remoto sin cobertura mínima')
    }
    writeStorage(this.storage, raw)
    return { snapshot, origin: 'remote', loadedAt: nowMs, generatedAtMs }
  }
}

export function createHttpFetcher(
  url: () => string = () =>
    new URL(
      'snapshot.json',
      typeof document !== 'undefined' ? document.baseURI : 'http://localhost/',
    ).toString(),
  timeoutMs: number = DEFAULT_TIMEOUT_MS,
  maxBytes: number = DEFAULT_MAX_BYTES,
): RemoteFetcher {
  return {
    async fetchSnapshot(nowMs: number): Promise<string> {
      const target = new URL(url())
      target.searchParams.set('v', String(nowMs))
      const controller = new AbortController()
      const timer = setTimeout(() => controller.abort(), timeoutMs)
      try {
        const response = await fetch(target.toString(), {
          cache: 'no-store',
          signal: controller.signal,
          headers: { Accept: 'application/json' },
        })
        if (!response.ok) throw new SnapshotRefreshError(`HTTP ${response.status}`)
        const contentLength = response.headers.get('content-length')
        if (contentLength != null && Number(contentLength) > maxBytes) {
          throw new SnapshotRefreshError('Snapshot remoto demasiado grande')
        }
        const buffer = await response.arrayBuffer()
        if (buffer.byteLength > maxBytes) {
          throw new SnapshotRefreshError('Snapshot remoto demasiado grande')
        }
        return new TextDecoder('utf-8').decode(buffer)
      } catch (error) {
        if (error instanceof SnapshotRefreshError) throw error
        throw new SnapshotRefreshError('No se pudo descargar el snapshot')
      } finally {
        clearTimeout(timer)
      }
    },
  }
}

function browserStorage(): SnapshotStorage {
  return {
    read() {
      try {
        return window.localStorage.getItem(SNAPSHOT_CACHE_KEY)
      } catch {
        return null
      }
    },
    write(raw: string) {
      try {
        window.localStorage.setItem(SNAPSHOT_CACHE_KEY, raw)
      } catch {
        // Sin almacenamiento disponible: se conserva solo en memoria.
      }
    },
  }
}

export function createBrowserRepository(now: () => number = Date.now): SnapshotRepository {
  return new SnapshotRepository({
    remote: createHttpFetcher(),
    storage: browserStorage(),
    fallbackRaw: FALLBACK_SNAPSHOT_RAW,
    now,
  })
}

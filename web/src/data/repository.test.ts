import { afterEach, describe, expect, it, vi } from 'vitest'
import { FIXTURE_NOW_MS, memoryStorage, testRepository } from '../test/helpers'
import { FIXTURE_NOW_MS as NOW, readSnapshotFixtureRaw } from '../test/fixtures'
import {
  SnapshotRefreshError,
  createBrowserRepository,
  createHttpFetcher,
} from './repository'

function clone<T>(value: T): any {
  return JSON.parse(JSON.stringify(value))
}

function rawWithGeneratedAt(iso: string): Record<string, unknown> {
  const raw = clone(readSnapshotFixtureRaw())
  raw.generated_at = iso
  return raw
}

afterEach(() => {
  vi.useRealTimers()
})

describe('SnapshotRepository', () => {
  it('bootstrap falls back to embedded snapshot when no cache', () => {
    const repo = testRepository()
    const loaded = repo.bootstrap(FIXTURE_NOW_MS)
    expect(loaded.origin).toBe('bundled')
    expect(loaded.snapshot.locations).toHaveLength(6)
    expect(loaded.loadedAt).toBe(FIXTURE_NOW_MS)
    expect(loaded.generatedAtMs).toBe(Date.parse('2026-12-28T14:43:04-03:00'))
  })

  it('bootstrap uses valid cached raw and ignores corrupt cache', () => {
    const raw = JSON.stringify(readSnapshotFixtureRaw())
    const cached = testRepository({ storage: memoryStorage({ 'modo-alerta.snapshot.v1': raw }) })
    const fromCache = cached.bootstrap(FIXTURE_NOW_MS)
    expect(fromCache.origin).toBe('cache')
    expect(fromCache.snapshot.locations[0].id).toBe('asuncion')

    const corrupt = testRepository({
      storage: memoryStorage({ 'modo-alerta.snapshot.v1': '{json roto' }),
    })
    expect(corrupt.bootstrap(FIXTURE_NOW_MS).origin).toBe('bundled')
  })

  it('bootstrap ignores future or low-quality cache and low-quality bundled fallback', async () => {
    const future = rawWithGeneratedAt('2030-01-01T00:00:00-03:00')
    const futureRepo = testRepository({
      storage: memoryStorage({ 'modo-alerta.snapshot.v1': JSON.stringify(future) }),
    })
    expect(futureRepo.bootstrap(FIXTURE_NOW_MS).origin).toBe('bundled')

    const lowQuality = clone(readSnapshotFixtureRaw())
    lowQuality.locations.forEach((location: any, index: number) => {
      if (index >= 3) {
        location.river = { ...location.river, level: null }
        location.weather = null
      }
    })
    const lowCacheRepo = testRepository({
      storage: memoryStorage({ 'modo-alerta.snapshot.v1': JSON.stringify(lowQuality) }),
    })
    expect(lowCacheRepo.bootstrap(FIXTURE_NOW_MS).origin).toBe('bundled')

    const lowBundleRepo = testRepository({
      storage: memoryStorage(),
      fallbackRaw: lowQuality,
    })
    expect(() => lowBundleRepo.bootstrap(FIXTURE_NOW_MS)).toThrow()

    const noHourly = clone(readSnapshotFixtureRaw())
    noHourly.locations.forEach((location: any, index: number) => {
      if (index >= 3) location.weather = { ...location.weather, hourly: [] }
    })
    const noHourlyRepo = testRepository({
      remote: { fetchSnapshot: async () => JSON.stringify(noHourly) },
    })
    await expect(noHourlyRepo.refresh(null, FIXTURE_NOW_MS)).rejects.toBeInstanceOf(
      SnapshotRefreshError,
    )
  })

  it('refresh fetches, validates, saves raw and returns remote', async () => {
    const storage = memoryStorage()
    const repo = testRepository({ storage })
    const loaded = await repo.refresh(null, FIXTURE_NOW_MS)
    expect(loaded.origin).toBe('remote')
    expect(loaded.generatedAtMs).toBe(Date.parse('2026-12-27T17:30:00-03:00'))
    expect(storage.data['modo-alerta.snapshot.v1']).toContain('"schema_version"')
  })

  it('refresh rejects older-than-cache, future >10min and low-quality snapshots without overwriting cache', async () => {
    const originalRaw = JSON.stringify(readSnapshotFixtureRaw())
    const storage = memoryStorage({ 'modo-alerta.snapshot.v1': originalRaw })
    const repo = testRepository({ storage })
    const current = repo.bootstrap(FIXTURE_NOW_MS)

    const older = rawWithGeneratedAt('2026-12-27T15:00:00-03:00')
    const olderRepo = testRepository({
      storage,
      remote: { fetchSnapshot: async () => JSON.stringify(older) },
    })
    await expect(olderRepo.refresh(current, FIXTURE_NOW_MS)).rejects.toBeInstanceOf(
      SnapshotRefreshError,
    )
    expect(storage.data['modo-alerta.snapshot.v1']).toBe(originalRaw)

    const future = rawWithGeneratedAt('2026-12-27T19:45:00-03:00')
    const futureRepo = testRepository({
      storage: memoryStorage(),
      remote: { fetchSnapshot: async () => JSON.stringify(future) },
    })
    await expect(futureRepo.refresh(null, FIXTURE_NOW_MS)).rejects.toBeInstanceOf(
      SnapshotRefreshError,
    )

    const lowQuality = clone(readSnapshotFixtureRaw())
    lowQuality.locations.forEach((location: any, index: number) => {
      if (index >= 3) {
        location.river = { ...location.river, level: null }
        location.weather = null
      }
    })
    const lowRepo = testRepository({
      storage: memoryStorage(),
      remote: { fetchSnapshot: async () => JSON.stringify(lowQuality) },
    })
    await expect(lowRepo.refresh(null, FIXTURE_NOW_MS)).rejects.toBeInstanceOf(
      SnapshotRefreshError,
    )
  })

  it('refresh accepts remote older than bundled fallback when there is no cache', async () => {
    const repo = testRepository({
      storage: memoryStorage(),
      remote: { fetchSnapshot: async () => JSON.stringify(readSnapshotFixtureRaw()) },
    })
    const bundled = repo.bootstrap(FIXTURE_NOW_MS)
    expect(bundled.origin).toBe('bundled')
    const loaded = await repo.refresh(bundled, FIXTURE_NOW_MS)
    expect(loaded.origin).toBe('remote')
  })

  it('refresh maps network and JSON errors to SnapshotRefreshError', async () => {
    const failing = testRepository({
      remote: {
        fetchSnapshot: async () => {
          throw new Error('offline')
        },
      },
    })
    await expect(failing.refresh(null, FIXTURE_NOW_MS)).rejects.toBeInstanceOf(
      SnapshotRefreshError,
    )
    const badJson = testRepository({
      remote: { fetchSnapshot: async () => '<html>' },
    })
    await expect(badJson.refresh(null, FIXTURE_NOW_MS)).rejects.toBeInstanceOf(
      SnapshotRefreshError,
    )
  })

  it('storage write failure still returns remote snapshot', async () => {
    const storage = memoryStorage()
    storage.write = () => {
      throw new DOMException('quota', 'QuotaExceededError')
    }
    const repo = testRepository({ storage })
    const loaded = await repo.refresh(null, FIXTURE_NOW_MS)
    expect(loaded.origin).toBe('remote')
  })

  it('browser fallback works when localStorage throws and bootstrap throws if fallback invalid', () => {
    const getItem = vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new DOMException('denied', 'SecurityError')
    })
    const setItem = vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new DOMException('denied', 'SecurityError')
    })
    try {
      const repo = createBrowserRepository(() => FIXTURE_NOW_MS)
      expect(repo.bootstrap(FIXTURE_NOW_MS).origin).toBe('bundled')
    } finally {
      getItem.mockRestore()
      setItem.mockRestore()
    }
    const invalidFallback = testRepository({ fallbackRaw: { nope: true } })
    expect(() => invalidFallback.bootstrap(FIXTURE_NOW_MS)).toThrow()
  })
})

function fakeResponse(options: {
  ok?: boolean
  status?: number
  contentLength?: string | null
  body?: Uint8Array
}) {
  const bytes = options.body ?? new TextEncoder().encode(JSON.stringify(readSnapshotFixtureRaw()))
  return {
    ok: options.ok ?? true,
    status: options.status ?? 200,
    headers: {
      get: (name: string) =>
        name.toLowerCase() === 'content-length' ? (options.contentLength ?? null) : null,
    },
    arrayBuffer: async () => bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength),
  } as unknown as Response
}

describe('createHttpFetcher', () => {
  it('requests snapshot with cache-busting, no-store and abort signal', async () => {
    const fetchMock = vi.fn(async (_input: RequestInfo | URL, _init?: RequestInit) =>
      fakeResponse({}),
    )
    vi.stubGlobal('fetch', fetchMock)
    const fetcher = createHttpFetcher(() => 'https://example.test/snapshot.json')
    const raw = await fetcher.fetchSnapshot(1234)
    expect(JSON.parse(raw).schema_version).toBe(1)
    const [url, init] = fetchMock.mock.calls[0]
    expect(url).toBe('https://example.test/snapshot.json?v=1234')
    expect(init?.cache).toBe('no-store')
    expect(init?.signal).toBeInstanceOf(AbortSignal)
    vi.unstubAllGlobals()
  })

  it('rejects non-ok, oversized body and content-length over limit', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => fakeResponse({ ok: false, status: 500 })))
    await expect(createHttpFetcher(() => 'https://x.test/s').fetchSnapshot(1)).rejects.toThrow()

    vi.stubGlobal(
      'fetch',
      vi.fn(async () => fakeResponse({ contentLength: '2000001' })),
    )
    await expect(createHttpFetcher(() => 'https://x.test/s').fetchSnapshot(1)).rejects.toThrow()

    const big = new Uint8Array(2_000_001)
    vi.stubGlobal('fetch', vi.fn(async () => fakeResponse({ body: big })))
    await expect(createHttpFetcher(() => 'https://x.test/s').fetchSnapshot(1)).rejects.toThrow()
    vi.unstubAllGlobals()
  })

  it('aborts on timeout', async () => {
    vi.useFakeTimers()
    const fetchMock = vi.fn(
      (_input: RequestInfo | URL, init?: RequestInit) =>
        new Promise<Response>((_resolve, reject) => {
          init?.signal?.addEventListener('abort', () => reject(new DOMException('aborted', 'AbortError')))
        }),
    )
    vi.stubGlobal('fetch', fetchMock)
    const fetcher = createHttpFetcher(() => 'https://x.test/s', 50)
    const pending = fetcher.fetchSnapshot(1)
    const assertion = expect(pending).rejects.toThrow()
    await vi.advanceTimersByTimeAsync(60)
    await assertion
    vi.unstubAllGlobals()
  })
})

// Mantiene el named export en el bundle de tests.
void NOW

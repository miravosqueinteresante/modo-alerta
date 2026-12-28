import { FALLBACK_SNAPSHOT_RAW } from '../data/fallback'
import {
  SnapshotRepository,
  type RemoteFetcher,
  type SnapshotStorage,
} from '../data/repository'
import { FIXTURE_NOW_MS, readSnapshotFixtureRaw } from './fixtures'

export { FIXTURE_NOW_MS }

export type MemoryStorage = SnapshotStorage & { data: Record<string, string> }

export function memoryStorage(initial: Record<string, string> = {}): MemoryStorage {
  const data: Record<string, string> = { ...initial }
  return {
    data,
    read: () => data['modo-alerta.snapshot.v1'] ?? null,
    write: (raw: string) => {
      data['modo-alerta.snapshot.v1'] = raw
    },
  }
}

export interface TestRepositoryOverrides {
  remote?: RemoteFetcher
  storage?: SnapshotStorage
  fallbackRaw?: unknown
  now?: () => number
}

export function testRepository(overrides: TestRepositoryOverrides = {}): SnapshotRepository {
  return new SnapshotRepository({
    remote:
      overrides.remote ??
      ({
        fetchSnapshot: async () => JSON.stringify(readSnapshotFixtureRaw()),
      } satisfies RemoteFetcher),
    storage: overrides.storage ?? memoryStorage(),
    fallbackRaw: overrides.fallbackRaw ?? FALLBACK_SNAPSHOT_RAW,
    now: overrides.now ?? (() => FIXTURE_NOW_MS),
  })
}

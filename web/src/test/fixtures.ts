import { readFileSync } from 'node:fs'
import { basename, resolve } from 'node:path'

function repoRoot(): string {
  const cwd = process.cwd()
  return basename(cwd) === 'web' ? resolve(cwd, '..') : cwd
}

export function readRepoJson(relPath: string): unknown {
  const path = resolve(repoRoot(), relPath)
  return JSON.parse(readFileSync(path, 'utf8'))
}

export function readSnapshotFixtureRaw(): Record<string, unknown> {
  return readRepoJson('app/src/test/resources/snapshot_valid.json') as Record<string, unknown>
}

export function readFallbackRaw(): unknown {
  return readRepoJson('app/src/main/assets/fallback_snapshot.json')
}

export const FIXTURE_NOW_MS = Date.parse('2026-12-27T19:30:00-03:00')

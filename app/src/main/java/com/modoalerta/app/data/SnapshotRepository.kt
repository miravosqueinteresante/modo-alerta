package com.modoalerta.app.data

import java.time.OffsetDateTime

class SnapshotRepository(
    private val remote: SnapshotRemote,
    private val storage: SnapshotStorage,
    private val parser: SnapshotParser = SnapshotParser,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun load(): SnapshotLoadResult {
        val now = clock()
        val cached = storage.readCache()
            ?.let { raw -> runCatching { parser.parse(raw) }.getOrNull() }
            ?.takeIf { passesQuality(it) && !isFutureBeyondSkew(it, now) }

        val remoteRaw = runCatching { remote.fetch() }.getOrNull()
        val remoteSnapshot = remoteRaw
            ?.takeIf { it.toByteArray(Charsets.UTF_8).size <= MAX_SNAPSHOT_BYTES }
            ?.let { raw -> runCatching { parser.parse(raw) }.getOrNull() }
            ?.takeIf { passesQuality(it) && !isFutureBeyondSkew(it, now) }
            ?.takeIf { candidate -> cached == null || !isOlder(candidate, cached) }

        if (remoteSnapshot != null && remoteRaw != null) {
            runCatching { storage.writeCache(remoteRaw) }
            return SnapshotLoadResult(
                snapshot = remoteSnapshot,
                origin = SnapshotOrigin.REMOTE,
                ageMillis = ageMillis(remoteSnapshot.generatedAt, now),
            )
        }

        if (cached != null) {
            return SnapshotLoadResult(
                snapshot = cached,
                origin = SnapshotOrigin.CACHE,
                ageMillis = ageMillis(cached.generatedAt, now),
            )
        }

        val bundled = storage.readBundled()
            ?.let { raw -> runCatching { parser.parse(raw) }.getOrNull() }
            ?.takeIf(::passesQuality)
        if (bundled != null) {
            return SnapshotLoadResult(
                snapshot = bundled,
                origin = SnapshotOrigin.BUNDLED,
                ageMillis = ageMillis(bundled.generatedAt, now),
            )
        }

        throw SnapshotParseException("No hay snapshot válido disponible")
    }

    private fun passesQuality(snapshot: Snapshot): Boolean {
        val riverCount = snapshot.locations.count { it.river?.level != null }
        val weatherCount = snapshot.locations.count { it.weather?.hourly?.isNotEmpty() == true }
        return riverCount >= MIN_COVERAGE && weatherCount >= MIN_COVERAGE
    }

    private fun isFutureBeyondSkew(snapshot: Snapshot, now: Long): Boolean {
        val generated = parseMillis(snapshot.generatedAt) ?: return true
        return generated > now + MAX_FUTURE_SKEW_MS
    }

    private fun isOlder(candidate: Snapshot, reference: Snapshot): Boolean {
        val candidateMillis = parseMillis(candidate.generatedAt) ?: return true
        val referenceMillis = parseMillis(reference.generatedAt) ?: return false
        return candidateMillis < referenceMillis
    }

    private fun ageMillis(generatedAt: String?, now: Long): Long? {
        val generated = parseMillis(generatedAt) ?: return null
        return (now - generated).coerceAtLeast(0L)
    }

    private fun parseMillis(iso: String?): Long? =
        iso?.let { runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() }

    private companion object {
        const val MIN_COVERAGE = 4
        const val MAX_SNAPSHOT_BYTES = 2 * 1024 * 1024
        const val MAX_FUTURE_SKEW_MS = 10 * 60 * 1000L
    }
}

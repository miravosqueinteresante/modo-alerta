package com.modoalerta.app.data

enum class SnapshotOrigin { REMOTE, CACHE, BUNDLED }

data class SnapshotLoadResult(
    val snapshot: Snapshot,
    val origin: SnapshotOrigin,
    val ageMillis: Long?,
)

fun interface SnapshotRemote {
    suspend fun fetch(): String
}

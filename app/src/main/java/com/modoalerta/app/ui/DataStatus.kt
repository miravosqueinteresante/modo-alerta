package com.modoalerta.app.ui

import com.modoalerta.app.data.SnapshotOrigin

enum class DataChipState { LIVE, STALE, CACHE, BUNDLED, SYNC }

private const val STALE_AFTER_MS = 3 * 60 * 60 * 1000L

fun dataChipState(
    origin: SnapshotOrigin?,
    ageMillis: Long?,
    isRefreshing: Boolean,
): DataChipState = when {
    isRefreshing -> DataChipState.SYNC
    origin == SnapshotOrigin.REMOTE -> {
        if (ageMillis != null && ageMillis <= STALE_AFTER_MS) DataChipState.LIVE else DataChipState.STALE
    }
    origin == SnapshotOrigin.CACHE -> DataChipState.CACHE
    origin == SnapshotOrigin.BUNDLED -> DataChipState.BUNDLED
    else -> DataChipState.STALE
}

fun dataChipLabel(state: DataChipState): String = when (state) {
    DataChipState.LIVE -> "LIVE"
    DataChipState.STALE -> "DESACTUALIZADO"
    DataChipState.CACHE -> "CACHÉ"
    DataChipState.BUNDLED -> "RESPALDO"
    DataChipState.SYNC -> "SYNC…"
}

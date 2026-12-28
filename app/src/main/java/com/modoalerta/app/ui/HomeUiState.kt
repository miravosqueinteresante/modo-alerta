package com.modoalerta.app.ui

import com.modoalerta.app.data.Snapshot
import com.modoalerta.app.data.SnapshotOrigin

sealed interface HomeUiState {
    data object Loading : HomeUiState

    data class Content(
        val snapshot: Snapshot,
        val selectedLocationId: String,
        val origin: SnapshotOrigin,
        val ageMillis: Long?,
        val isRefreshing: Boolean = false,
        val showNews: Boolean = false,
        val showSources: Boolean = false,
        val showCrisis: Boolean = false,
    ) : HomeUiState

    data class Error(val message: String) : HomeUiState
}

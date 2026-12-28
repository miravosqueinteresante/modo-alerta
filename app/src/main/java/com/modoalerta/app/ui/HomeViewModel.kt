package com.modoalerta.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.modoalerta.app.data.SelectedLocationStore
import com.modoalerta.app.data.SnapshotLoadResult
import com.modoalerta.app.data.SnapshotRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: SnapshotRepository,
    private val selectedStore: SelectedLocationStore,
) : ViewModel() {
    private val _state = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var savedId: String? = null

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val requested = savedId ?: runCatching { selectedStore.selectedId.first() }.getOrNull()
            savedId = requested
            _state.value = HomeUiState.Loading
            try {
                val result = repository.load()
                _state.value = result.toContent(requested)
            } catch (_: Exception) {
                _state.value = HomeUiState.Error("No se pudieron cargar los datos")
            }
        }
    }

    fun refresh() {
        val current = _state.value as? HomeUiState.Content ?: return
        _state.value = current.copy(isRefreshing = true)
        viewModelScope.launch {
            val result = runCatching { repository.load() }.getOrNull()
            val latest = _state.value as? HomeUiState.Content ?: current
            if (result == null) {
                _state.value = latest.copy(isRefreshing = false)
                return@launch
            }
            val selectedId = latest.selectedLocationId.takeIf { id ->
                result.snapshot.locations.any { it.id == id }
            } ?: result.snapshot.locations.firstOrNull()?.id.orEmpty()
            savedId = selectedId
            _state.value = latest.copy(
                snapshot = result.snapshot,
                selectedLocationId = selectedId,
                origin = result.origin,
                ageMillis = result.ageMillis,
                isRefreshing = false,
            )
        }
    }

    fun selectLocation(id: String) {
        val current = _state.value as? HomeUiState.Content ?: return
        if (current.snapshot.locations.none { it.id == id }) return
        _state.value = current.copy(selectedLocationId = id)
        savedId = id
        viewModelScope.launch {
            runCatching { selectedStore.set(id) }
        }
    }

    fun setShowNews(show: Boolean) {
        updateContent { it.copy(showNews = show) }
    }

    fun setShowSources(show: Boolean) {
        updateContent { it.copy(showSources = show) }
    }

    fun setShowCrisis(show: Boolean) {
        updateContent { it.copy(showCrisis = show) }
    }

    private fun updateContent(transform: (HomeUiState.Content) -> HomeUiState.Content) {
        val current = _state.value as? HomeUiState.Content ?: return
        _state.value = transform(current)
    }

    private fun SnapshotLoadResult.toContent(requested: String?): HomeUiState.Content {
        val id = requested?.takeIf { candidate ->
            snapshot.locations.any { it.id == candidate }
        } ?: snapshot.locations.firstOrNull()?.id.orEmpty()
        return HomeUiState.Content(
            snapshot = snapshot,
            selectedLocationId = id,
            origin = origin,
            ageMillis = ageMillis,
        )
    }
}

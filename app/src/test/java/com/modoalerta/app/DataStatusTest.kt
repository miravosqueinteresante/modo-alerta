package com.modoalerta.app

import com.modoalerta.app.data.SnapshotOrigin
import com.modoalerta.app.ui.DataChipState
import com.modoalerta.app.ui.dataChipLabel
import com.modoalerta.app.ui.dataChipState
import org.junit.Assert.assertEquals
import org.junit.Test

class DataStatusTest {
    private val hour = 60 * 60 * 1000L

    @Test
    fun `live only for fresh remote data`() {
        assertEquals(DataChipState.LIVE, dataChipState(SnapshotOrigin.REMOTE, 1 * hour, isRefreshing = false))
        assertEquals(DataChipState.LIVE, dataChipState(SnapshotOrigin.REMOTE, 3 * hour, isRefreshing = false))
        assertEquals(DataChipState.STALE, dataChipState(SnapshotOrigin.REMOTE, 3 * hour + 1, isRefreshing = false))
        assertEquals(DataChipState.STALE, dataChipState(SnapshotOrigin.REMOTE, null, isRefreshing = false))
    }

    @Test
    fun `cache bundled and unknown origins never show live`() {
        assertEquals(DataChipState.CACHE, dataChipState(SnapshotOrigin.CACHE, 1 * hour, isRefreshing = false))
        assertEquals(DataChipState.BUNDLED, dataChipState(SnapshotOrigin.BUNDLED, 1 * hour, isRefreshing = false))
        assertEquals(DataChipState.STALE, dataChipState(null, 1 * hour, isRefreshing = false))
        assertEquals("LIVE", dataChipLabel(DataChipState.LIVE))
        assertEquals("DESACTUALIZADO", dataChipLabel(DataChipState.STALE))
        assertEquals("CACHÉ", dataChipLabel(DataChipState.CACHE))
        assertEquals("RESPALDO", dataChipLabel(DataChipState.BUNDLED))
        assertEquals("SYNC…", dataChipLabel(DataChipState.SYNC))
    }

    @Test
    fun `refreshing overrides any origin with sync`() {
        for (origin in listOf(SnapshotOrigin.REMOTE, SnapshotOrigin.CACHE, SnapshotOrigin.BUNDLED, null)) {
            assertEquals(DataChipState.SYNC, dataChipState(origin, 1 * hour, isRefreshing = true))
        }
    }
}

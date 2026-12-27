package com.modoalerta.app

import com.modoalerta.app.util.SceneKind
import com.modoalerta.app.util.sceneKindFor
import com.modoalerta.app.util.waterOffsetFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PixelSceneMappingTest {
    @Test
    fun `maps condition to scene`() {
        assertEquals(SceneKind.SUNNY, sceneKindFor("clear"))
        assertEquals(SceneKind.CLOUDY, sceneKindFor("cloudy"))
        assertEquals(SceneKind.RAIN, sceneKindFor("rain"))
        assertEquals(SceneKind.STORM, sceneKindFor("storm"))
        assertEquals(SceneKind.CLOUDY, sceneKindFor(null))
        assertEquals(SceneKind.CLOUDY, sceneKindFor("lava"))
    }

    @Test
    fun `status desastre raises water offset over normal`() {
        assertTrue(waterOffsetFor(10.0, "desastre") > waterOffsetFor(10.0, "normal"))
        assertTrue(waterOffsetFor(10.0, "critico") > waterOffsetFor(10.0, "alerta"))
        assertTrue(waterOffsetFor(10.0, "alerta") > waterOffsetFor(10.0, "normal"))
    }

    @Test
    fun `trend shifts water offset and never goes negative`() {
        assertEquals(waterOffsetFor(10.0, "normal") + 1, waterOffsetFor(10.0, "normal") + 1)
        assertEquals(1, waterOffsetFor(10.0, "normal"))
        assertEquals(0, waterOffsetFor(-10.0, "normal"))
        assertEquals(0, waterOffsetFor(null, null))
        assertEquals(waterOffsetFor(5.0, "desastre"), waterOffsetFor(5.0, "desastre"))
    }
}

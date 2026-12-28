package com.modoalerta.app

import com.modoalerta.app.data.RiverMilestone
import com.modoalerta.app.ui.chart.MilestoneKind
import com.modoalerta.app.ui.chart.buildRiverChartData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RiverChartModelTest {
    private fun milestone(
        kind: String,
        value: Double,
        date: String,
        source: String = "DMH",
        derived: Boolean = false,
        record: String? = null,
    ) = RiverMilestone(
        kind = kind,
        valueM = value,
        observedAt = date,
        source = source,
        derived = derived,
        record = record,
    )

    @Test
    fun `orders all milestones by height but keeps recent trend chronological`() {
        val data = buildRiverChartData(
            listOf(
                milestone("actual", 9.37, "2026-12-27", "SIAGUAPY"),
                milestone("max_historico", 10.05, "1983-05-29"),
                milestone("min_historico", -0.49, "1944-10-06"),
                milestone("ayer", 9.25, "2026-12-26", derived = true),
            ),
        )!!
        assertEquals(listOf("MÍN", "AYER*", "HOY", "MÁX"), data.points.map { it.label })
        assertEquals(
            listOf(MilestoneKind.MIN_HISTORICO, MilestoneKind.AYER, MilestoneKind.ACTUAL, MilestoneKind.MAX_HISTORICO),
            data.points.map { it.kind },
        )
        assertEquals("06/10/44", data.points.first().dateLabel)
        assertEquals("29/05/83", data.points.last().dateLabel)
        assertTrue(data.points[1].isDerived)
        assertTrue(data.points[2].isCurrent)
        assertFalse(data.points[0].isCurrent)

        assertEquals(listOf(MilestoneKind.AYER, MilestoneKind.ACTUAL), data.trendPoints.map { it.kind })
        assertEquals(listOf(9.25, 9.37), data.trendPoints.map { it.valueM })
        assertEquals(-0.49, data.historicalMin!!.valueM, 0.001)
        assertEquals(10.05, data.historicalMax!!.valueM, 0.001)
        // Trend scale ignores the 1944 minimum: 12 cm spread padded to the 40 cm minimum span.
        assertEquals(9.05, data.yMin, 0.001)
        assertEquals(9.57, data.yMax, 0.001)
        assertEquals(0.52, data.rangeM, 0.001)
    }

    @Test
    fun `concepcion evolution goes from yesterday to today and references stay out of line`() {
        val data = buildRiverChartData(
            listOf(
                milestone("min_historico", 0.34, "1968-01-07"),
                milestone("actual", 9.62, "2026-12-27", "SIAGUAPY"),
                milestone("ayer", 9.69, "2026-12-26", derived = true),
                milestone("max_historico", 9.70, "2026-12-25"),
            ),
        )!!
        // Height order still describes the set of milestones.
        assertEquals(listOf("MÍN", "HOY", "AYER*", "MÁX"), data.points.map { it.label })
        // Trend line is strictly chronological: AYER (26/12) on the left, HOY (27/12) on the right.
        assertEquals(listOf(MilestoneKind.AYER, MilestoneKind.ACTUAL), data.trendPoints.map { it.kind })
        assertEquals(listOf("2026-12-26", "2026-12-27"), data.trendPoints.map { it.observedAt })
        assertEquals(listOf(9.69, 9.62), data.trendPoints.map { it.valueM })
        assertEquals(9.70, data.historicalMax!!.valueM, 0.001)
        assertEquals(0.34, data.historicalMin!!.valueM, 0.001)
        // Spread is 7 cm: padded to the 40 cm minimum span (+ 15 % margins) => 52 cm.
        assertEquals(9.395, data.yMin, 0.001)
        assertEquals(9.915, data.yMax, 0.001)
        assertEquals(0.52, data.rangeM, 0.001)
    }

    @Test
    fun `asuncion record shows actual as historical maximum reference`() {
        val data = buildRiverChartData(
            listOf(
                milestone("min_historico", -1.61, "2024-11-02"),
                milestone("ayer", 9.09, "2026-12-26", derived = true),
                milestone("actual", 9.17, "2026-12-27", "SIAGUAPY", record = "max_equal"),
            ),
        )!!
        assertEquals(listOf(MilestoneKind.AYER, MilestoneKind.ACTUAL), data.trendPoints.map { it.kind })
        assertEquals("HOY = MÁX HISTÓRICO", data.trendPoints.last().label)
        assertNull(data.historicalMax)
        assertEquals(-1.61, data.historicalMin!!.valueM, 0.001)
    }

    @Test
    fun `record labels actual and omits max historico defensively`() {
        val equal = buildRiverChartData(
            listOf(
                milestone("min_historico", -1.61, "2024-11-02"),
                milestone("actual", 9.17, "2026-12-27", "SIAGUAPY", record = "max_equal"),
                milestone("max_historico", 9.17, "2026-12-27"),
            ),
        )!!
        assertEquals(listOf("MÍN", "HOY = MÁX HISTÓRICO"), equal.points.map { it.label })
        assertFalse(equal.points.any { it.kind == MilestoneKind.MAX_HISTORICO })
        assertNull(equal.historicalMax)
        assertEquals(listOf(MilestoneKind.ACTUAL), equal.trendPoints.map { it.kind })

        val newMax = buildRiverChartData(
            listOf(
                milestone("ayer", 9.22, "2026-12-26", derived = true),
                milestone("actual", 9.30, "2026-12-27", "SIAGUAPY", record = "new_max"),
            ),
        )!!
        assertEquals("HOY = NUEVO MÁX", newMax.points.last().label)
        assertEquals(listOf(MilestoneKind.AYER, MilestoneKind.ACTUAL), newMax.trendPoints.map { it.kind })
        assertNull(newMax.historicalMax)
        assertNull(newMax.historicalMin)
    }

    @Test
    fun `fallback creates single current point or null`() {
        val single = buildRiverChartData(emptyList(), fallbackLevelM = 9.17, fallbackObservedAt = "2026-12-27")!!
        assertEquals(1, single.points.size)
        assertEquals(1, single.trendPoints.size)
        assertNull(single.historicalMin)
        assertNull(single.historicalMax)
        assertEquals(MilestoneKind.ACTUAL, single.trendPoints.first().kind)
        assertEquals("HOY", single.trendPoints.first().label)
        assertEquals("27/12/26", single.trendPoints.first().dateLabel)
        assertTrue(single.trendPoints.first().isCurrent)

        assertNull(buildRiverChartData(emptyList()))
        assertNull(buildRiverChartData(emptyList(), fallbackLevelM = 9.17, fallbackObservedAt = "no-es-fecha"))
    }

    @Test
    fun `ignores invalid milestones and computes padded trend range`() {
        val single = buildRiverChartData(listOf(milestone("actual", 9.17, "2026-12-27", "SIAGUAPY")))!!
        assertEquals(9.17 - 0.26, single.yMin, 0.001)
        assertEquals(9.17 + 0.26, single.yMax, 0.001)
        assertEquals(0.52, single.rangeM, 0.001)

        // Defensive case: historical milestones without an actual point still yield a range.
        val range = buildRiverChartData(
            listOf(
                milestone("min_historico", -0.49, "1944-10-06"),
                milestone("max_historico", 10.05, "1983-05-29"),
            ),
        )!!
        assertEquals(listOf(MilestoneKind.MIN_HISTORICO, MilestoneKind.MAX_HISTORICO), range.trendPoints.map { it.kind })
        assertEquals(13.702, range.rangeM, 0.001)

        val filtered = buildRiverChartData(
            listOf(
                milestone("otro", 1.0, "2026-12-27"),
                milestone("actual", 99.0, "2026-12-27"),
                milestone("ayer", 9.0, "fecha-mala", derived = true),
                milestone("actual", 9.17, "2026-12-27", "SIAGUAPY"),
            ),
        )!!
        assertEquals(1, filtered.points.size)
        assertEquals("HOY", filtered.points.first().label)
    }
}

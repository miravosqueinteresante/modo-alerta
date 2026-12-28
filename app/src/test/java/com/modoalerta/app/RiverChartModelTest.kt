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
    fun `orders points by height and labels each milestone with date`() {
        val data = buildRiverChartData(
            listOf(
                milestone("actual", 9.37, "2026-12-27", "SIAGUAPY"),
                milestone("max_historico", 10.05, "1983-05-29"),
                milestone("min_historico", -0.49, "1944-10-06"),
                milestone("ayer", 9.25, "2026-12-26", derived = true),
            ),
        )!!
        assertEquals(
            listOf("MÍN", "AYER*", "HOY", "MÁX"),
            data.points.map { it.label },
        )
        assertEquals(
            listOf(MilestoneKind.MIN_HISTORICO, MilestoneKind.AYER, MilestoneKind.ACTUAL, MilestoneKind.MAX_HISTORICO),
            data.points.map { it.kind },
        )
        assertEquals("06/10/44", data.points.first().dateLabel)
        assertEquals("29/05/83", data.points.last().dateLabel)
        assertTrue(data.points[1].isDerived)
        assertTrue(data.points[2].isCurrent)
        assertFalse(data.points[0].isCurrent)
        // The 1944 minimum is far from the current level: it moves to the range rail.
        assertEquals(
            listOf(MilestoneKind.AYER, MilestoneKind.ACTUAL, MilestoneKind.MAX_HISTORICO),
            data.detailPoints.map { it.kind },
        )
        val overview = data.overview!!
        assertEquals(-0.49, overview.minPoint.valueM, 0.001)
        assertEquals(10.05, overview.maxPoint.valueM, 0.001)
    }

    @Test
    fun `concepcion keeps recent cluster readable with historical rail`() {
        val data = buildRiverChartData(
            listOf(
                milestone("min_historico", 0.34, "1968-01-07"),
                milestone("actual", 9.62, "2026-12-27", "SIAGUAPY"),
                milestone("ayer", 9.69, "2026-12-26", derived = true),
                milestone("max_historico", 9.70, "2026-12-25"),
            ),
        )!!
        assertEquals(listOf("MÍN", "HOY", "AYER*", "MÁX"), data.points.map { it.label })
        assertEquals(
            listOf(MilestoneKind.ACTUAL, MilestoneKind.AYER, MilestoneKind.MAX_HISTORICO),
            data.detailPoints.map { it.kind },
        )
        val overview = data.overview!!
        assertEquals(0.34, overview.minPoint.valueM, 0.001)
        assertEquals(9.70, overview.maxPoint.valueM, 0.001)
        assertEquals((9.62 - 0.34) / (9.70 - 0.34), overview.currentFraction, 0.001)
        // Spread is 8 cm, below the 40 cm minimum detail span: 40 cm + 15 % margins.
        assertEquals(0.52, data.rangeM, 0.001)
        assertEquals(9.40, data.yMin, 0.001)
        assertEquals(9.92, data.yMax, 0.001)
    }

    @Test
    fun `asuncion keeps ayer and actual focused while minimum goes to rail`() {
        val data = buildRiverChartData(
            listOf(
                milestone("min_historico", -1.61, "2024-11-02"),
                milestone("ayer", 9.09, "2026-12-26", derived = true),
                milestone("actual", 9.17, "2026-12-27", "SIAGUAPY", record = "max_equal"),
            ),
        )!!
        assertEquals(listOf(MilestoneKind.AYER, MilestoneKind.ACTUAL), data.detailPoints.map { it.kind })
        val overview = data.overview!!
        assertEquals(-1.61, overview.minPoint.valueM, 0.001)
        assertEquals(9.17, overview.maxPoint.valueM, 0.001)
        assertEquals(1.0, overview.currentFraction, 0.0001)
        assertEquals("HOY = MÁX HISTÓRICO", overview.maxPoint.label)
    }

    @Test
    fun `small ranges keep every milestone in detail without rail`() {
        val data = buildRiverChartData(
            listOf(
                milestone("min_historico", 5.8, "2020-01-01"),
                milestone("ayer", 6.0, "2026-12-26", derived = true),
                milestone("actual", 6.2, "2026-12-27", "SIAGUAPY"),
                milestone("max_historico", 6.5, "2019-01-01"),
            ),
        )!!
        assertEquals(4, data.detailPoints.size)
        assertNull(data.overview)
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

        val newMax = buildRiverChartData(
            listOf(
                milestone("ayer", 9.22, "2026-12-26", derived = true),
                milestone("actual", 9.30, "2026-12-27", "SIAGUAPY", record = "new_max"),
            ),
        )!!
        assertEquals("HOY = NUEVO MÁX", newMax.points.last().label)
        assertNull(newMax.overview)
    }

    @Test
    fun `fallback creates single current point or null`() {
        val single = buildRiverChartData(emptyList(), fallbackLevelM = 9.17, fallbackObservedAt = "2026-12-27")!!
        assertEquals(1, single.points.size)
        assertEquals(1, single.detailPoints.size)
        assertNull(single.overview)
        assertEquals(MilestoneKind.ACTUAL, single.points.first().kind)
        assertEquals("HOY", single.points.first().label)
        assertEquals("27/12/26", single.points.first().dateLabel)
        assertTrue(single.points.first().isCurrent)

        assertNull(buildRiverChartData(emptyList()))
        assertNull(buildRiverChartData(emptyList(), fallbackLevelM = 9.17, fallbackObservedAt = "no-es-fecha"))
    }

    @Test
    fun `ignores invalid milestones and computes padded y range with minimum detail span`() {
        val single = buildRiverChartData(listOf(milestone("actual", 9.17, "2026-12-27", "SIAGUAPY")))!!
        assertEquals(9.17 - 0.26, single.yMin, 0.001)
        assertEquals(9.17 + 0.26, single.yMax, 0.001)
        assertEquals(0.52, single.rangeM, 0.001)

        val range = buildRiverChartData(
            listOf(
                milestone("min_historico", -0.49, "1944-10-06"),
                milestone("max_historico", 10.05, "1983-05-29"),
            ),
        )!!
        assertEquals(13.702, range.rangeM, 0.001)
        assertNull(range.overview)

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

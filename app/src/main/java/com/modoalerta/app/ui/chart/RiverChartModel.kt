package com.modoalerta.app.ui.chart

import com.modoalerta.app.data.RiverMilestone
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

enum class MilestoneKind(val raw: String, val order: Int) {
    MIN_HISTORICO("min_historico", 0),
    AYER("ayer", 1),
    ACTUAL("actual", 2),
    MAX_HISTORICO("max_historico", 3),
}

data class RiverChartPoint(
    val kind: MilestoneKind,
    val valueM: Double,
    val observedAt: String,
    val dateLabel: String,
    val label: String,
    val isCurrent: Boolean,
    val isDerived: Boolean,
    val record: String?,
)

data class RiverChartData(
    /** All valid milestones sorted by height ascending (reference/description use). */
    val points: List<RiverChartPoint>,
    /**
     * Recent level evolution in chronological order: AYER first, HOY last (today always
     * on the right). Historical extremes are NOT part of this series because their
     * dates are arbitrary and would reverse or stretch the time axis.
     */
    val trendPoints: List<RiverChartPoint>,
    val historicalMin: RiverChartPoint?,
    val historicalMax: RiverChartPoint?,
    val yMin: Double,
    val yMax: Double,
    val rangeM: Double,
)

private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yy", Locale.US)
private val ALLOWED_RECORDS = setOf("max_equal", "new_max")
private const val MIN_LEVEL = -5.0
private const val MAX_LEVEL = 45.0
private const val MIN_TREND_SPAN_M = 0.40

private data class RawPoint(
    val kind: MilestoneKind,
    val valueM: Double,
    val observedAt: LocalDate,
    val record: String?,
)

fun buildRiverChartData(
    milestones: List<RiverMilestone>,
    fallbackLevelM: Double? = null,
    fallbackObservedAt: String? = null,
): RiverChartData? {
    val parsed = milestones.mapNotNull { milestone ->
        val kind = MilestoneKind.entries.firstOrNull { it.raw == milestone.kind } ?: return@mapNotNull null
        val value = milestone.valueM?.takeIf { it.isFinite() && it in MIN_LEVEL..MAX_LEVEL } ?: return@mapNotNull null
        val date = milestone.observedAt?.let { raw ->
            runCatching { LocalDate.parse(raw) }.getOrNull()
        } ?: return@mapNotNull null
        val record = milestone.record?.takeIf { kind == MilestoneKind.ACTUAL && it in ALLOWED_RECORDS }
        RawPoint(kind = kind, valueM = value, observedAt = date, record = record)
    }.toMutableList()

    if (parsed.isEmpty() && fallbackLevelM != null && fallbackLevelM.isFinite() && fallbackLevelM in MIN_LEVEL..MAX_LEVEL) {
        val date = fallbackObservedAt?.let { raw -> runCatching { LocalDate.parse(raw) }.getOrNull() }
        if (date != null) {
            parsed.add(RawPoint(MilestoneKind.ACTUAL, fallbackLevelM, date, null))
        }
    }
    if (parsed.isEmpty()) return null

    val deduped = parsed.distinctBy { it.kind }
    val hasRecord = deduped.any { it.kind == MilestoneKind.ACTUAL && it.record != null }
    val visible = if (hasRecord) deduped.filterNot { it.kind == MilestoneKind.MAX_HISTORICO } else deduped
    val sorted = visible.sortedWith(compareBy({ it.valueM }, { it.kind.order }))

    val points = sorted.map { point ->
        val label = when (point.kind) {
            MilestoneKind.MIN_HISTORICO -> "MÍN"
            MilestoneKind.AYER -> "AYER*"
            MilestoneKind.ACTUAL -> when (point.record) {
                "max_equal" -> "HOY = MÁX HISTÓRICO"
                "new_max" -> "HOY = NUEVO MÁX"
                else -> "HOY"
            }
            MilestoneKind.MAX_HISTORICO -> "MÁX"
        }
        RiverChartPoint(
            kind = point.kind,
            valueM = point.valueM,
            observedAt = point.observedAt.toString(),
            dateLabel = point.observedAt.format(DATE_FORMAT),
            label = label,
            isCurrent = point.kind == MilestoneKind.ACTUAL,
            isDerived = point.kind == MilestoneKind.AYER,
            record = point.record,
        )
    }

    val ayer = points.firstOrNull { it.kind == MilestoneKind.AYER }
    val actual = points.firstOrNull { it.kind == MilestoneKind.ACTUAL }
    val trendPoints = when {
        ayer != null && actual != null -> listOf(ayer, actual)
        actual != null -> listOf(actual)
        // Defensive fallback for synthetic snapshots without an actual milestone.
        else -> points.sortedBy { it.observedAt }
    }

    val trendMin = trendPoints.minOf { it.valueM }
    val trendMax = trendPoints.maxOf { it.valueM }
    val span = max(trendMax - trendMin, MIN_TREND_SPAN_M)
    val center = (trendMax + trendMin) / 2.0
    val margin = span * 0.15
    val yMin = center - span / 2.0 - margin
    val yMax = center + span / 2.0 + margin

    return RiverChartData(
        points = points,
        trendPoints = trendPoints,
        historicalMin = points.firstOrNull { it.kind == MilestoneKind.MIN_HISTORICO },
        historicalMax = points.firstOrNull { it.kind == MilestoneKind.MAX_HISTORICO },
        yMin = yMin,
        yMax = yMax,
        rangeM = yMax - yMin,
    )
}

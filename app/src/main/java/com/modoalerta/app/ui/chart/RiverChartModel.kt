package com.modoalerta.app.ui.chart

import com.modoalerta.app.data.RiverMilestone
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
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

/**
 * Full historical range shown as a context rail when recent milestones are too
 * close to each other to be readable on a single height axis (e.g. Concepción).
 */
data class RiverChartOverview(
    val minPoint: RiverChartPoint,
    val maxPoint: RiverChartPoint,
    /** Position of the current level inside [minPoint.valueM, maxPoint.valueM], 0..1. */
    val currentFraction: Double,
)

data class RiverChartData(
    /** Every valid milestone sorted by height ascending. */
    val points: List<RiverChartPoint>,
    /** Focused milestones drawn on the auto-scaled detail chart. */
    val detailPoints: List<RiverChartPoint>,
    /** Non-null only when at least one milestone was moved out of the detail chart. */
    val overview: RiverChartOverview?,
    val yMin: Double,
    val yMax: Double,
    val rangeM: Double,
)

private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yy", Locale.US)
private val ALLOWED_RECORDS = setOf("max_equal", "new_max")
private const val MIN_LEVEL = -5.0
private const val MAX_LEVEL = 45.0
private const val MIN_DETAIL_SPAN_M = 0.40
private const val FOCUS_FRACTION = 0.25
private const val FOCUS_MIN_M = 0.5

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

    val fullMin = points.first()
    val fullMax = points.last()
    val totalSpan = fullMax.valueM - fullMin.valueM
    val actualPoint = points.firstOrNull { it.kind == MilestoneKind.ACTUAL }

    // Keep AYER and ACTUAL always focused. Historical extremes only join the detail
    // chart when they are close enough to the current level; otherwise they live in
    // the historical range rail so the detail chart remains readable.
    val detailPoints = if (actualPoint == null) {
        points
    } else {
        val threshold = max(FOCUS_MIN_M, totalSpan * FOCUS_FRACTION)
        points.filter { point ->
            point.kind == MilestoneKind.AYER ||
                point.kind == MilestoneKind.ACTUAL ||
                abs(point.valueM - actualPoint.valueM) <= threshold
        }.ifEmpty { points }
    }

    val overview = if (detailPoints.size < points.size) {
        val span = max(totalSpan, 0.001)
        val currentValue = actualPoint?.valueM ?: fullMin.valueM
        RiverChartOverview(
            minPoint = fullMin,
            maxPoint = fullMax,
            currentFraction = ((currentValue - fullMin.valueM) / span).coerceIn(0.0, 1.0),
        )
    } else {
        null
    }

    val detailMin = detailPoints.minOf { it.valueM }
    val detailMax = detailPoints.maxOf { it.valueM }
    val span = max(detailMax - detailMin, MIN_DETAIL_SPAN_M)
    val center = (detailMax + detailMin) / 2.0
    val margin = span * 0.15
    val yMin = center - span / 2.0 - margin
    val yMax = center + span / 2.0 + margin
    return RiverChartData(
        points = points,
        detailPoints = detailPoints,
        overview = overview,
        yMin = yMin,
        yMax = yMax,
        rangeM = yMax - yMin,
    )
}

package com.modoalerta.app.util

enum class SceneKind { SUNNY, CLOUDY, RAIN, STORM }

fun sceneKindFor(condition: String?): SceneKind = when (condition) {
    "clear" -> SceneKind.SUNNY
    "cloudy" -> SceneKind.CLOUDY
    "rain" -> SceneKind.RAIN
    "storm" -> SceneKind.STORM
    else -> SceneKind.CLOUDY
}

fun waterOffsetFor(trendCm: Double?, status: String?): Int {
    val statusOffset = when (status) {
        "desastre" -> 6
        "critico" -> 4
        "alerta" -> 2
        else -> 0
    }
    val trendOffset = when {
        trendCm == null || !trendCm.isFinite() || trendCm == 0.0 -> 0
        trendCm > 0 -> 1
        else -> -1
    }
    return (statusOffset + trendOffset).coerceAtLeast(0)
}

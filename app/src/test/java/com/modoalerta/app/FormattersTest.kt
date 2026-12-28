package com.modoalerta.app

import com.modoalerta.app.data.DailyRain
import com.modoalerta.app.data.ForecastInfo
import com.modoalerta.app.data.HourlyWeather
import com.modoalerta.app.data.RainBasin
import com.modoalerta.app.data.RainPoint
import com.modoalerta.app.data.SheltersInfo
import com.modoalerta.app.data.WeatherInfo
import com.modoalerta.app.ui.basinAverageLastDays
import com.modoalerta.app.ui.conditionLabel
import com.modoalerta.app.ui.formatCount
import com.modoalerta.app.ui.formatMeterRange
import com.modoalerta.app.ui.formatPeakWindow
import com.modoalerta.app.ui.formatUncertainty
import com.modoalerta.app.ui.isForecastExpired
import com.modoalerta.app.ui.isOfficialForecastExpired
import com.modoalerta.app.ui.isShelterDirectoryExpired
import com.modoalerta.app.ui.thresholdRelation
import com.modoalerta.app.ui.formatAge
import com.modoalerta.app.ui.formatDate
import com.modoalerta.app.ui.formatLevel
import com.modoalerta.app.ui.formatMm
import com.modoalerta.app.ui.formatPercent
import com.modoalerta.app.ui.formatRelativeTime
import com.modoalerta.app.ui.formatTemp
import com.modoalerta.app.ui.formatTrend
import com.modoalerta.app.ui.formatWind
import com.modoalerta.app.ui.isForecastExpired
import com.modoalerta.app.ui.rainNext24h
import com.modoalerta.app.ui.rainNext3h
import com.modoalerta.app.ui.rainNowLabel
import com.modoalerta.app.ui.rainProbabilityNext24h
import com.modoalerta.app.ui.rainProbabilityNext3h
import com.modoalerta.app.ui.statusLabel
import com.modoalerta.app.ui.tempMax24h
import com.modoalerta.app.ui.tempMin24h
import com.modoalerta.app.ui.weatherCodeLabel
import com.modoalerta.app.ui.weatherConditionLabel
import java.time.OffsetDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersTest {
    private fun millis(iso: String): Long = OffsetDateTime.parse(iso).toInstant().toEpochMilli()

    private fun weather(hourly: List<HourlyWeather>, validUntil: String = "2026-12-28T17:00:00-03:00") =
        WeatherInfo(
            modeledAt = "2026-12-27T17:00:00-03:00",
            validFrom = "2026-12-27T17:00:00-03:00",
            validUntil = validUntil,
            temperatureC = 29.8,
            condition = "rain",
            hourly = hourly,
            source = "Open-Meteo",
            sourceUrl = "https://open-meteo.com/",
        )

    @Test
    fun `formats level with comma decimal`() {
        assertEquals("9,01 m", formatLevel(9.01))
        assertEquals("9,17 m", formatLevel(9.17))
    }

    @Test
    fun `null level is sin dato`() {
        assertEquals("Sin dato", formatLevel(null))
    }

    @Test
    fun `formats positive negative and zero trend`() {
        assertEquals("+14 cm", formatTrend(14.0))
        assertEquals("-3 cm", formatTrend(-3.0))
        assertEquals("-118 cm", formatTrend(-118.0))
        assertEquals("0 cm", formatTrend(0.0))
        assertEquals("Sin dato", formatTrend(null))
    }

    @Test
    fun `status labels are Spanish and safe`() {
        assertEquals("Normal", statusLabel("normal"))
        assertEquals("Alerta", statusLabel("alerta"))
        assertEquals("Crítico", statusLabel("critico"))
        assertEquals("Desastre", statusLabel("desastre"))
        assertEquals("Sin dato", statusLabel("otro"))
        assertEquals("Sin dato", statusLabel(null))
    }

    @Test
    fun `condition labels are Spanish and safe`() {
        assertEquals("Despejado", conditionLabel("clear"))
        assertEquals("Nublado", conditionLabel("cloudy"))
        assertEquals("Lluvia", conditionLabel("rain"))
        assertEquals("Tormenta", conditionLabel("storm"))
        assertEquals("Sin dato", conditionLabel("lava"))
    }

    @Test
    fun `detailed weather code labels cover sky and rain states`() {
        assertEquals("Despejado", weatherCodeLabel(0.0))
        assertEquals("Parcialmente nublado", weatherCodeLabel(2.0))
        assertEquals("Cubierto", weatherCodeLabel(3.0))
        assertEquals("Llovizna", weatherCodeLabel(51.0))
        assertEquals("Lluvia débil", weatherCodeLabel(61.0))
        assertEquals("Lluvia fuerte", weatherCodeLabel(65.0))
        assertEquals("Chaparrones", weatherCodeLabel(81.0))
        assertEquals("Tormenta", weatherCodeLabel(95.0))
        assertEquals("Tormenta con granizo", weatherCodeLabel(99.0))
        assertNull(weatherCodeLabel(null))
        assertNull(weatherCodeLabel(123.0))
    }

    @Test
    fun `weather condition prefers detailed code and falls back to broad condition`() {
        val withCode = WeatherInfo(condition = "cloudy", weatherCode = 51.0)
        assertEquals("Llovizna", weatherConditionLabel(withCode))
        assertEquals("Nublado", weatherConditionLabel(WeatherInfo(condition = "cloudy")))
        assertEquals("Sin dato", weatherConditionLabel(null))
    }

    @Test
    fun `rain now label reports current precipitation or absence`() {
        assertEquals("Lloviendo ahora · 0,4 mm", rainNowLabel(WeatherInfo(precipitationMm = 0.4)))
        assertEquals("Sin precipitación ahora", rainNowLabel(WeatherInfo(precipitationMm = 0.0)))
        assertNull(rainNowLabel(WeatherInfo()))
    }

    @Test
    fun `formats percent and wind with Spanish decimal and safe fallbacks`() {
        assertEquals("66 %", formatPercent(65.6))
        assertEquals("Sin dato", formatPercent(null))
        assertEquals("11,4 km/h", formatWind(11.4))
        assertEquals("Sin dato", formatWind(null))
    }

    @Test
    fun `formats dates and ages`() {
        assertEquals("27/12", formatDate("2026-12-27"))
        assertEquals("Sin dato", formatDate(null))
        assertEquals("recién", formatAge(30_000L))
        assertEquals("hace 2 h", formatAge(2 * 60 * 60 * 1000L))
        assertEquals("hace 1 d", formatAge(26 * 60 * 60 * 1000L))
        assertEquals("antigüedad desconocida", formatAge(null))
        assertEquals(
            "hace 2 h",
            formatRelativeTime("2026-12-27T15:30:00-03:00", millis("2026-12-27T17:30:00-03:00")),
        )
    }

    @Test
    fun `formats rain and temperature with Spanish decimal`() {
        assertEquals("12 mm", formatMm(12.0))
        assertEquals("12,5 mm", formatMm(12.46))
        assertEquals("Sin dato", formatMm(null))
        assertEquals("29,8 °C", formatTemp(29.8))
        assertEquals("Sin dato", formatTemp(null))
    }

    @Test
    fun `computes next three hours rain from hourly series`() {
        val weather = weather(
            listOf(
                HourlyWeather("2026-12-27T17:00:00-03:00", 1.0, 28.0),
                HourlyWeather("2026-12-27T18:00:00-03:00", 2.0, 27.0),
                HourlyWeather("2026-12-27T19:00:00-03:00", 3.0, 26.0),
                HourlyWeather("2026-12-27T20:00:00-03:00", 4.0, 25.0),
            ),
        )
        val now = millis("2026-12-27T17:30:00-03:00")
        assertEquals(9.0, rainNext3h(weather, now)!!, 0.001)
        assertNull(rainNext24h(weather, now))
        assertFalse(isForecastExpired(weather, now))
    }

    @Test
    fun `computes 24h rain and temperature extremes`() {
        val entries = (0 until 25).map { index ->
            val total = 17 + index
            val day = if (total >= 24) "2026-12-28" else "2026-12-27"
            HourlyWeather(
                time = day + "T" + "%02d".format(total % 24) + ":00:00-03:00",
                precipitationMm = 1.0,
                temperatureC = 20.0 + index,
            )
        }
        val weather = weather(entries)
        val now = millis("2026-12-27T17:30:00-03:00")
        assertEquals(24.0, rainNext24h(weather, now)!!, 0.001)
        assertEquals(3.0, rainNext3h(weather, now)!!, 0.001)
        assertEquals(44.0, tempMax24h(weather, now)!!, 0.001)
        assertEquals(21.0, tempMin24h(weather, now)!!, 0.001)
    }

    @Test
    fun `computes peak rain probability for next 3 and 24 hours`() {
        val entries = (0 until 25).map { index ->
            val total = 17 + index
            val day = if (total >= 24) "2026-12-28" else "2026-12-27"
            HourlyWeather(
                time = day + "T" + "%02d".format(total % 24) + ":00:00-03:00",
                precipitationMm = 0.0,
                temperatureC = 25.0,
                precipitationProbabilityPct = 10.0 + (index % 7) * 10.0,
            )
        }
        val weather = weather(entries)
        val now = millis("2026-12-27T17:30:00-03:00")
        // Future entries for 3 h: 18:00 (index 1 = 20 %), 19:00 (30 %), 20:00 (40 %).
        assertEquals(40.0, rainProbabilityNext3h(weather, now)!!, 0.001)
        // 24 h window peaks at index 8 (18:00 next day = 10 + 1*10? indices 1..24, max at 7/14/21 = 70 %).
        assertEquals(70.0, rainProbabilityNext24h(weather, now)!!, 0.001)
        assertNull(rainProbabilityNext3h(weather(emptyList()), now))
        assertNull(rainProbabilityNext24h(weather(emptyList()), now))
    }

    @Test
    fun `probability is null when any hour in the window lacks a value`() {
        val entries = listOf(
            HourlyWeather("2026-12-27T18:00:00-03:00", 0.0, 25.0, 40.0),
            HourlyWeather("2026-12-27T19:00:00-03:00", 0.0, 25.0, null),
        )
        val now = millis("2026-12-27T17:30:00-03:00")
        assertNull(rainProbabilityNext3h(weather(entries), now))
    }

    @Test
    fun `threshold relation formats meters above or missing`() {
        assertEquals("1,17 m sobre", thresholdRelation(9.17, 8.0))
        assertEquals("faltan 0,13 m", thresholdRelation(9.37, 9.5))
        assertEquals("en el umbral", thresholdRelation(9.0, 9.0))
        assertEquals("Sin dato", thresholdRelation(null, 8.0))
        assertEquals("Sin dato", thresholdRelation(9.0, null))
    }

    @Test
    fun `forecast and meter helper formatters`() {
        assertEquals("9,50–9,70 m", formatMeterRange(9.5, 9.7))
        assertEquals("9,80 m", formatMeterRange(9.8, 9.8))
        assertEquals("Sin dato", formatMeterRange(null, 9.8))
        assertEquals("26/12–05/01", formatPeakWindow("2026-12-26", "2027-01-05"))
        assertEquals("28/12", formatPeakWindow("2026-12-28", "2026-12-28"))
        assertNull(formatPeakWindow(null, null))
        assertEquals("±0,20 m", formatUncertainty(0.2))
        assertNull(formatUncertainty(null))
        assertEquals("1.100", formatCount(1100))
        assertEquals("Sin dato", formatCount(null))
    }

    @Test
    fun `forecast and shelter directory expire by date`() {
        val forecast = ForecastInfo(validoHasta = "2027-01-05")
        val now = millis("2026-12-28T14:00:00-03:00")
        assertFalse(isOfficialForecastExpired(forecast, now))
        assertTrue(isOfficialForecastExpired(forecast, millis("2027-01-06T00:01:00-03:00")))
        assertTrue(isOfficialForecastExpired(null, now))
        val shelters = SheltersInfo(validUntil = "2026-12-30T23:59:59-03:00")
        assertFalse(isShelterDirectoryExpired(shelters, now))
        assertTrue(isShelterDirectoryExpired(shelters, millis("2026-12-31T00:00:01-03:00")))
        assertTrue(isShelterDirectoryExpired(null, now))
    }

    @Test
    fun `basin average last days computes simple average across proxy points`() {
        fun point(name: String, values: List<Double>) = RainPoint(
            name = name,
            daily = values.mapIndexed { index, mm ->
                DailyRain(date = "2026-11-" + "%02d".format(1 + index), mm = mm)
            },
        )
        val basin = RainBasin(
            id = "alto_paraguay",
            name = "Cuenca alta",
            points = listOf(
                point("A", listOf(1.0, 2.0, 3.0, 4.0)),
                point("B", listOf(2.0, 2.0, 2.0, 2.0)),
            ),
        )
        assertEquals(5.5, basinAverageLastDays(basin, 2)!!, 0.001)
        assertEquals(9.0, basinAverageLastDays(basin, 4)!!, 0.001)
        assertNull(basinAverageLastDays(basin, 5))
        assertNull(basinAverageLastDays(RainBasin(points = emptyList()), 2))
    }

    @Test
    fun `expired forecast hides rain and temperature extremes`() {
        val entries = (0 until 25).map { index ->
            val total = 17 + index
            val day = if (total >= 24) "2026-12-28" else "2026-12-27"
            HourlyWeather(
                time = day + "T" + "%02d".format(total % 24) + ":00:00-03:00",
                precipitationMm = 1.0,
                temperatureC = 25.0,
            )
        }
        val weather = weather(entries, validUntil = "2026-12-28T17:00:00-03:00")
        val afterExpiry = millis("2026-12-28T17:00:01-03:00")
        assertTrue(isForecastExpired(weather, afterExpiry))
        assertNull(rainNext3h(weather, afterExpiry))
        assertNull(rainNext24h(weather, afterExpiry))
        assertNull(tempMax24h(weather, afterExpiry))
        assertNull(tempMin24h(weather, afterExpiry))
    }
}

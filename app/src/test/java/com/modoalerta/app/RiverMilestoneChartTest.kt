package com.modoalerta.app

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.modoalerta.app.data.RiverInfo
import com.modoalerta.app.data.RiverLevel
import com.modoalerta.app.data.RiverMilestone
import com.modoalerta.app.ui.components.RiverMilestoneChart
import com.modoalerta.app.ui.theme.ModoAlertaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class RiverMilestoneChartTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun river(
        milestones: List<RiverMilestone>,
        levelValue: Double? = 9.37,
        levelDate: String? = "2026-12-27",
        status: String = "critico",
    ) = RiverInfo(
        station = "Pilar",
        level = if (levelValue != null && levelDate != null) {
            RiverLevel(
                valueM = levelValue,
                status = status,
                observedAt = levelDate,
                source = "SIAGUAPY",
                sourceUrl = "https://siaguapy.mades.gov.py/alertas-hidrologicas",
            )
        } else {
            null
        },
        milestones = milestones,
    )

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

    private fun setChart(river: RiverInfo?) {
        composeRule.setContent {
            ModoAlertaTheme {
                RiverMilestoneChart(river = river)
            }
        }
    }

    @Test
    fun `draws chronological evolution line, dated legend and historical reference cards`() {
        setChart(
            river(
                listOf(
                    milestone("min_historico", -0.49, "1944-10-06"),
                    milestone("ayer", 9.25, "2026-12-26", derived = true),
                    milestone("actual", 9.37, "2026-12-27", "SIAGUAPY"),
                    milestone("max_historico", 10.05, "1983-05-29"),
                ),
            ),
        )
        composeRule.onNodeWithText("EVOLUCIÓN 24 H").assertExists()
        composeRule.onNodeWithContentDescription(
            "Evolución de Pilar: AYER* 9,25 m (26/12/26), derivado de variación 24 h; " +
                "HOY 9,37 m (27/12/26). Referencias: MÁX histórico 10,05 m (29/05/83); " +
                "MÍN histórico -0,49 m (06/10/44)",
        ).assertExists()
        composeRule.onNodeWithText("AYER* · 26/12/26").assertExists()
        composeRule.onNodeWithText("HOY · 27/12/26").assertExists()
        composeRule.onNodeWithText("REFERENCIAS HISTÓRICAS").assertExists()
        composeRule.onNodeWithText("MÍN HISTÓRICO").assertExists()
        composeRule.onNodeWithText("-0,49 m").assertExists()
        composeRule.onNodeWithText("06/10/1944").assertExists()
        composeRule.onNodeWithText("MÁX HISTÓRICO").assertExists()
        composeRule.onNodeWithText("10,05 m").assertExists()
        composeRule.onNodeWithText("29/05/1983").assertExists()
        composeRule.onNodeWithText("* AYER derivado de la variación de 24 h (DMH).").assertExists()
        composeRule.onNodeWithText("RANGO HISTÓRICO").assertDoesNotExist()
    }

    @Test
    fun `concepcion evolution is chronological yesterday left today right with max and min cards`() {
        setChart(
            river(
                listOf(
                    milestone("min_historico", 0.34, "1968-01-07"),
                    milestone("actual", 9.62, "2026-12-27", "SIAGUAPY"),
                    milestone("ayer", 9.69, "2026-12-26", derived = true),
                    milestone("max_historico", 9.70, "2026-12-25"),
                ),
                levelValue = 9.62,
                status = "desastre",
            ),
        )
        // AYER (26/12) comes before HOY (27/12) in the accessible description and legend.
        composeRule.onNodeWithContentDescription(
            "Evolución de Pilar: AYER* 9,69 m (26/12/26), derivado de variación 24 h; " +
                "HOY 9,62 m (27/12/26). Referencias: MÁX histórico 9,70 m (25/12/26); " +
                "MÍN histórico 0,34 m (07/01/68)",
        ).assertExists()
        composeRule.onNodeWithText("AYER* · 26/12/26").assertExists()
        composeRule.onNodeWithText("HOY · 27/12/26").assertExists()
        composeRule.onNodeWithText("MÁX HISTÓRICO").assertExists()
        composeRule.onNodeWithText("9,70 m").assertExists()
        composeRule.onNodeWithText("25/12/2026").assertExists()
        composeRule.onNodeWithText("MÍN HISTÓRICO").assertExists()
        composeRule.onNodeWithText("0,34 m").assertExists()
        composeRule.onNodeWithText("07/01/1968").assertExists()
        composeRule.onNodeWithText("RANGO HISTÓRICO").assertDoesNotExist()
        // No redundant summary duplicates the dates inside the cards.
        composeRule.onAllNodesWithText("25/12/26", substring = true).assertCountEquals(0)
    }

    @Test
    fun `record labels are exposed as highlighted current reference card`() {
        setChart(
            river(
                listOf(
                    milestone("min_historico", -1.61, "2024-11-02"),
                    milestone("actual", 9.17, "2026-12-27", "SIAGUAPY", record = "max_equal"),
                ),
                levelValue = 9.17,
            ),
        )
        composeRule.onNodeWithContentDescription("HOY = MÁX HISTÓRICO", substring = true).assertExists()
        composeRule.onNodeWithText("HOY = MÁX HISTÓRICO").assertExists()
        composeRule.onNodeWithText("9,17 m").assertExists()
        composeRule.onNodeWithText("27/12/2026").assertExists()
        composeRule.onNodeWithText("MÁX HISTÓRICO").assertDoesNotExist()
        composeRule.onNodeWithText("MÍN HISTÓRICO").assertExists()
    }

    @Test
    fun `fallback without milestones shows single current point and no history section`() {
        setChart(river(emptyList(), levelValue = 9.37, levelDate = "2026-12-27"))
        composeRule.onNodeWithText("NIVEL ACTUAL").assertExists()
        composeRule.onNodeWithContentDescription(
            "Evolución de Pilar: HOY 9,37 m (27/12/26)",
        ).assertExists()
        composeRule.onNodeWithText("HOY · 27/12/26").assertExists()
        composeRule.onNodeWithText("REFERENCIAS HISTÓRICAS").assertDoesNotExist()
    }

    @Test
    fun `without milestones and without level shows explicit empty state`() {
        setChart(river(emptyList(), levelValue = null, levelDate = null))
        composeRule.onNodeWithText("SIN HITOS HISTÓRICOS").assertExists()
    }
}

package com.modoalerta.app

import androidx.compose.ui.test.junit4.createComposeRule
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
    fun `draws four milestones with dates and current emphasis`() {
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
        composeRule.onNodeWithContentDescription("Perfil de altura", substring = true).assertExists()
        composeRule.onNodeWithContentDescription("HOY 9,37 m", substring = true).assertExists()
        composeRule.onNodeWithText("HOY 9,37 (27/12/26)", substring = true).assertExists()
        composeRule.onNodeWithText("AYER*", substring = true).assertExists()
        composeRule.onNodeWithText("06/10/44", substring = true).assertExists()
        composeRule.onNodeWithText("29/05/83", substring = true).assertExists()
    }

    @Test
    fun `record labels are exposed in description and summary`() {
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
    }

    @Test
    fun `fallback without milestones shows single current point`() {
        setChart(river(emptyList(), levelValue = 9.37, levelDate = "2026-12-27"))
        composeRule.onNodeWithContentDescription("Perfil de altura de Pilar", substring = true).assertExists()
        composeRule.onNodeWithContentDescription("HOY 9,37 m", substring = true).assertExists()
    }

    @Test
    fun `without milestones and without level shows explicit empty state`() {
        setChart(river(emptyList(), levelValue = null, levelDate = null))
        composeRule.onNodeWithText("SIN HITOS HISTÓRICOS").assertExists()
    }
}

package com.tyson.milio.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.tyson.milio.features.settings.*
import com.tyson.milio.ui.theme.MilioTheme
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun settingsScreen_displaysAllSections() {
        composeTestRule.setContent {
            MilioTheme {
                SettingsContent(
                    uiState = SettingsUiState(),
                    onSparkRateChange = {},
                    onMedicationTimeChange = {},
                    onMedicationNameChange = {},
                    onNotificationsToggle = {},
                    onMedicationRemindersToggle = {},
                    onScheduleRemindersToggle = {},
                    onStreakAlertsToggle = {},
                    onDarkModeChange = {},
                    onGymDaysChange = {},
                    onExportData = {},
                    onImportData = {}
                )
            }
        }

        // Verify sections are displayed
        composeTestRule.onNodeWithText("Notifications", substring = true).assertExists()
        composeTestRule.onNodeWithText("Spark", substring = true).assertExists()
    }

    @Test
    fun settingsScreen_displaysSparkHourlyRate() {
        composeTestRule.setContent {
            MilioTheme {
                SettingsContent(
                    uiState = SettingsUiState(sparkHourlyRate = 30.0),
                    onSparkRateChange = {},
                    onMedicationTimeChange = {},
                    onMedicationNameChange = {},
                    onNotificationsToggle = {},
                    onMedicationRemindersToggle = {},
                    onScheduleRemindersToggle = {},
                    onStreakAlertsToggle = {},
                    onDarkModeChange = {},
                    onGymDaysChange = {},
                    onExportData = {},
                    onImportData = {}
                )
            }
        }

        composeTestRule.onNodeWithText("$30", substring = true).assertExists()
    }

    @Test
    fun settingsScreen_displaysMedicationTime() {
        composeTestRule.setContent {
            MilioTheme {
                SettingsContent(
                    uiState = SettingsUiState(medicationReminderTime = "09:00"),
                    onSparkRateChange = {},
                    onMedicationTimeChange = {},
                    onMedicationNameChange = {},
                    onNotificationsToggle = {},
                    onMedicationRemindersToggle = {},
                    onScheduleRemindersToggle = {},
                    onStreakAlertsToggle = {},
                    onDarkModeChange = {},
                    onGymDaysChange = {},
                    onExportData = {},
                    onImportData = {}
                )
            }
        }

        composeTestRule.onNodeWithText("9:00", substring = true).assertExists()
    }

    @Test
    fun settingsScreen_notificationToggleWorks() {
        var toggled = false

        composeTestRule.setContent {
            MilioTheme {
                SettingsContent(
                    uiState = SettingsUiState(notificationsEnabled = true),
                    onSparkRateChange = {},
                    onMedicationTimeChange = {},
                    onMedicationNameChange = {},
                    onNotificationsToggle = { toggled = true },
                    onMedicationRemindersToggle = {},
                    onScheduleRemindersToggle = {},
                    onStreakAlertsToggle = {},
                    onDarkModeChange = {},
                    onGymDaysChange = {},
                    onExportData = {},
                    onImportData = {}
                )
            }
        }

        // Find and click the notifications toggle
        composeTestRule.onAllNodesWithContentDescription("Toggle", substring = true)
            .onFirst()
            .performClick()
    }

    @Test
    fun settingsScreen_displaysGymDays() {
        composeTestRule.setContent {
            MilioTheme {
                SettingsContent(
                    uiState = SettingsUiState(gymDays = setOf(1, 2, 4, 5)), // Mon, Tue, Thu, Fri
                    onSparkRateChange = {},
                    onMedicationTimeChange = {},
                    onMedicationNameChange = {},
                    onNotificationsToggle = {},
                    onMedicationRemindersToggle = {},
                    onScheduleRemindersToggle = {},
                    onStreakAlertsToggle = {},
                    onDarkModeChange = {},
                    onGymDaysChange = {},
                    onExportData = {},
                    onImportData = {}
                )
            }
        }

        // Day chips should be visible
        composeTestRule.onNodeWithText("Mon", substring = true).assertExists()
        composeTestRule.onNodeWithText("Tue", substring = true).assertExists()
    }

    @Test
    fun settingsScreen_displaysDarkModeOptions() {
        composeTestRule.setContent {
            MilioTheme {
                SettingsContent(
                    uiState = SettingsUiState(darkModeEnabled = null), // System default
                    onSparkRateChange = {},
                    onMedicationTimeChange = {},
                    onMedicationNameChange = {},
                    onNotificationsToggle = {},
                    onMedicationRemindersToggle = {},
                    onScheduleRemindersToggle = {},
                    onStreakAlertsToggle = {},
                    onDarkModeChange = {},
                    onGymDaysChange = {},
                    onExportData = {},
                    onImportData = {}
                )
            }
        }

        composeTestRule.onNodeWithText("System", substring = true, ignoreCase = true).assertExists()
    }

    @Test
    fun settingsScreen_displaysBackupOptions() {
        composeTestRule.setContent {
            MilioTheme {
                SettingsContent(
                    uiState = SettingsUiState(),
                    onSparkRateChange = {},
                    onMedicationTimeChange = {},
                    onMedicationNameChange = {},
                    onNotificationsToggle = {},
                    onMedicationRemindersToggle = {},
                    onScheduleRemindersToggle = {},
                    onStreakAlertsToggle = {},
                    onDarkModeChange = {},
                    onGymDaysChange = {},
                    onExportData = {},
                    onImportData = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Export", substring = true, ignoreCase = true).assertExists()
        composeTestRule.onNodeWithText("Import", substring = true, ignoreCase = true).assertExists()
    }

    @Test
    fun settingsScreen_exportButtonWorks() {
        var exportCalled = false

        composeTestRule.setContent {
            MilioTheme {
                SettingsContent(
                    uiState = SettingsUiState(),
                    onSparkRateChange = {},
                    onMedicationTimeChange = {},
                    onMedicationNameChange = {},
                    onNotificationsToggle = {},
                    onMedicationRemindersToggle = {},
                    onScheduleRemindersToggle = {},
                    onStreakAlertsToggle = {},
                    onDarkModeChange = {},
                    onGymDaysChange = {},
                    onExportData = { exportCalled = true },
                    onImportData = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Export", substring = true, ignoreCase = true).performClick()

        assert(exportCalled) { "Export callback was not called" }
    }

    @Test
    fun settingsScreen_displaysLoadingState() {
        composeTestRule.setContent {
            MilioTheme {
                SettingsContent(
                    uiState = SettingsUiState(isLoading = true),
                    onSparkRateChange = {},
                    onMedicationTimeChange = {},
                    onMedicationNameChange = {},
                    onNotificationsToggle = {},
                    onMedicationRemindersToggle = {},
                    onScheduleRemindersToggle = {},
                    onStreakAlertsToggle = {},
                    onDarkModeChange = {},
                    onGymDaysChange = {},
                    onExportData = {},
                    onImportData = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("loading_indicator").assertExists()
    }
}

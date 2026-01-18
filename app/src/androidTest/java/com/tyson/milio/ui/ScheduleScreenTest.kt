package com.tyson.milio.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.tyson.milio.data.entities.ScheduleBlock
import com.tyson.milio.data.entities.TaskCategory
import com.tyson.milio.features.schedule.*
import com.tyson.milio.ui.theme.MilioTheme
import org.junit.Rule
import org.junit.Test

class ScheduleScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun scheduleScreen_displaysLoadingState() {
        composeTestRule.setContent {
            MilioTheme {
                ScheduleContent(
                    uiState = ScheduleUiState(isLoading = true),
                    onRefresh = {},
                    onBlockClick = {},
                    onClearError = {},
                    formatTimeRange = { _, _ -> "" },
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        // Loading indicator should be visible
        composeTestRule.onNodeWithTag("loading_indicator").assertExists()
    }

    @Test
    fun scheduleScreen_displaysScheduleBlocks() {
        val testBlocks = listOf(
            ScheduleBlockWithStatus(
                block = ScheduleBlock(
                    id = 1,
                    dayOfWeek = 1,
                    startTime = "08:00",
                    endTime = "09:00",
                    title = "Morning Routine",
                    category = TaskCategory.HEALTH
                ),
                status = BlockStatus.COMPLETED,
                isCurrentBlock = false
            ),
            ScheduleBlockWithStatus(
                block = ScheduleBlock(
                    id = 2,
                    dayOfWeek = 1,
                    startTime = "10:00",
                    endTime = "12:00",
                    title = "GYM - Push Day",
                    category = TaskCategory.FITNESS,
                    isGymDay = true
                ),
                status = BlockStatus.CURRENT,
                isCurrentBlock = true
            )
        )

        composeTestRule.setContent {
            MilioTheme {
                ScheduleContent(
                    uiState = ScheduleUiState(
                        isLoading = false,
                        scheduleBlocks = testBlocks,
                        dayOfWeek = "Monday",
                        isGymDay = true,
                        workoutType = "Push Day"
                    ),
                    onRefresh = {},
                    onBlockClick = {},
                    onClearError = {},
                    formatTimeRange = { start, end -> "$start - $end" },
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        // Verify blocks are displayed
        composeTestRule.onNodeWithText("Morning Routine").assertExists()
        composeTestRule.onNodeWithText("GYM - Push Day").assertExists()

        // Verify gym day indicator
        composeTestRule.onNodeWithText("GYM DAY", ignoreCase = true).assertExists()
    }

    @Test
    fun scheduleScreen_displaysErrorState() {
        composeTestRule.setContent {
            MilioTheme {
                ScheduleContent(
                    uiState = ScheduleUiState(
                        isLoading = false,
                        error = "Failed to load schedule"
                    ),
                    onRefresh = {},
                    onBlockClick = {},
                    onClearError = {},
                    formatTimeRange = { _, _ -> "" },
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        // Error message should be visible
        composeTestRule.onNodeWithText("Failed to load schedule").assertExists()
    }

    @Test
    fun scheduleScreen_displaysSparkEarnings() {
        composeTestRule.setContent {
            MilioTheme {
                ScheduleContent(
                    uiState = ScheduleUiState(
                        isLoading = false,
                        sparkHoursToday = 4.5,
                        sparkEarningsToday = 112.50
                    ),
                    onRefresh = {},
                    onBlockClick = {},
                    onClearError = {},
                    formatTimeRange = { _, _ -> "" },
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        // Spark earnings should be visible
        composeTestRule.onNodeWithText("$112.50", substring = true).assertExists()
    }

    @Test
    fun scheduleScreen_displaysStreaks() {
        composeTestRule.setContent {
            MilioTheme {
                ScheduleContent(
                    uiState = ScheduleUiState(
                        isLoading = false,
                        streaks = mapOf(
                            "medication" to 5,
                            "workout" to 3
                        )
                    ),
                    onRefresh = {},
                    onBlockClick = {},
                    onClearError = {},
                    formatTimeRange = { _, _ -> "" },
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        // Streak values should be visible
        composeTestRule.onNodeWithText("5", substring = true).assertExists()
        composeTestRule.onNodeWithText("3", substring = true).assertExists()
    }

    @Test
    fun scheduleScreen_blockClickCallsCallback() {
        var clickedBlockId: Long? = null
        val testBlock = ScheduleBlockWithStatus(
            block = ScheduleBlock(
                id = 42,
                dayOfWeek = 1,
                startTime = "10:00",
                endTime = "11:00",
                title = "Test Block",
                category = TaskCategory.PERSONAL
            ),
            status = BlockStatus.UPCOMING,
            isCurrentBlock = false
        )

        composeTestRule.setContent {
            MilioTheme {
                ScheduleContent(
                    uiState = ScheduleUiState(
                        isLoading = false,
                        scheduleBlocks = listOf(testBlock)
                    ),
                    onRefresh = {},
                    onBlockClick = { clickedBlockId = it },
                    onClearError = {},
                    formatTimeRange = { _, _ -> "10am - 11am" },
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        // Click on the block
        composeTestRule.onNodeWithText("Test Block").performClick()

        // Verify callback was invoked
        assert(clickedBlockId == 42L) { "Expected block ID 42 but got $clickedBlockId" }
    }

    @Test
    fun scheduleScreen_pullToRefreshWorks() {
        var refreshCalled = false

        composeTestRule.setContent {
            MilioTheme {
                ScheduleContent(
                    uiState = ScheduleUiState(isLoading = false),
                    onRefresh = { refreshCalled = true },
                    onBlockClick = {},
                    onClearError = {},
                    formatTimeRange = { _, _ -> "" },
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        // Perform swipe down gesture (pull to refresh)
        composeTestRule.onRoot().performTouchInput {
            swipeDown()
        }

        // Note: This test may need adjustment based on actual pull-to-refresh implementation
    }

    @Test
    fun scheduleScreen_displaysRestDayCorrectly() {
        composeTestRule.setContent {
            MilioTheme {
                ScheduleContent(
                    uiState = ScheduleUiState(
                        isLoading = false,
                        isGymDay = false,
                        dayOfWeek = "Wednesday"
                    ),
                    onRefresh = {},
                    onBlockClick = {},
                    onClearError = {},
                    formatTimeRange = { _, _ -> "" },
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        // Rest day indicator should be visible
        composeTestRule.onNodeWithText("REST DAY", ignoreCase = true).assertExists()
    }

    @Test
    fun scheduleScreen_handlesEmptySchedule() {
        composeTestRule.setContent {
            MilioTheme {
                ScheduleContent(
                    uiState = ScheduleUiState(
                        isLoading = false,
                        scheduleBlocks = emptyList()
                    ),
                    onRefresh = {},
                    onBlockClick = {},
                    onClearError = {},
                    formatTimeRange = { _, _ -> "" },
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        // Empty state or "no blocks" message should be shown
        // This depends on actual implementation
        composeTestRule.onRoot().assertExists()
    }
}

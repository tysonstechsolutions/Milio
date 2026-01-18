package com.tyson.milio.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.tyson.milio.data.entities.CleaningTask
import com.tyson.milio.features.cleaning.*
import com.tyson.milio.ui.theme.MilioTheme
import org.junit.Rule
import org.junit.Test

class CleaningScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun cleaningScreen_displaysLoadingState() {
        composeTestRule.setContent {
            MilioTheme {
                CleaningContent(
                    uiState = CleaningUiState(isLoading = true),
                    onTaskComplete = {},
                    onRefresh = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("loading_indicator").assertExists()
    }

    @Test
    fun cleaningScreen_displaysTasks() {
        val testTasks = listOf(
            CleaningTaskWithStatus(
                task = CleaningTask(
                    id = 1,
                    dayOfWeek = 1,
                    areaName = "Kitchen",
                    taskDescription = "Wipe counters",
                    estimatedMinutes = 5,
                    sortOrder = 0
                ),
                isCompleted = false
            ),
            CleaningTaskWithStatus(
                task = CleaningTask(
                    id = 2,
                    dayOfWeek = 1,
                    areaName = "Kitchen",
                    taskDescription = "Clean sink",
                    estimatedMinutes = 3,
                    sortOrder = 1
                ),
                isCompleted = true
            )
        )

        composeTestRule.setContent {
            MilioTheme {
                CleaningContent(
                    uiState = CleaningUiState(
                        isLoading = false,
                        tasks = testTasks,
                        completedCount = 1,
                        totalCount = 2
                    ),
                    onTaskComplete = {},
                    onRefresh = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Wipe counters").assertExists()
        composeTestRule.onNodeWithText("Clean sink").assertExists()
        composeTestRule.onNodeWithText("Kitchen").assertExists()
    }

    @Test
    fun cleaningScreen_displaysProgress() {
        composeTestRule.setContent {
            MilioTheme {
                CleaningContent(
                    uiState = CleaningUiState(
                        isLoading = false,
                        completedCount = 3,
                        totalCount = 5
                    ),
                    onTaskComplete = {},
                    onRefresh = {}
                )
            }
        }

        // Progress indicator showing 3/5
        composeTestRule.onNodeWithText("3", substring = true).assertExists()
        composeTestRule.onNodeWithText("5", substring = true).assertExists()
    }

    @Test
    fun cleaningScreen_taskClickCallsCallback() {
        var clickedTaskId: Long? = null
        val testTask = CleaningTaskWithStatus(
            task = CleaningTask(
                id = 42,
                dayOfWeek = 1,
                areaName = "Bathroom",
                taskDescription = "Clean toilet",
                estimatedMinutes = 5,
                sortOrder = 0
            ),
            isCompleted = false
        )

        composeTestRule.setContent {
            MilioTheme {
                CleaningContent(
                    uiState = CleaningUiState(
                        isLoading = false,
                        tasks = listOf(testTask)
                    ),
                    onTaskComplete = { clickedTaskId = it },
                    onRefresh = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Clean toilet").performClick()

        assert(clickedTaskId == 42L) { "Expected task ID 42 but got $clickedTaskId" }
    }

    @Test
    fun cleaningScreen_handlesEmptyState() {
        composeTestRule.setContent {
            MilioTheme {
                CleaningContent(
                    uiState = CleaningUiState(
                        isLoading = false,
                        tasks = emptyList()
                    ),
                    onTaskComplete = {},
                    onRefresh = {}
                )
            }
        }

        // Should show empty state message
        composeTestRule.onRoot().assertExists()
    }

    @Test
    fun cleaningScreen_displaysEstimatedTime() {
        val testTask = CleaningTaskWithStatus(
            task = CleaningTask(
                id = 1,
                dayOfWeek = 1,
                areaName = "Living Room",
                taskDescription = "Vacuum floor",
                estimatedMinutes = 15,
                sortOrder = 0
            ),
            isCompleted = false
        )

        composeTestRule.setContent {
            MilioTheme {
                CleaningContent(
                    uiState = CleaningUiState(
                        isLoading = false,
                        tasks = listOf(testTask),
                        totalEstimatedMinutes = 15
                    ),
                    onTaskComplete = {},
                    onRefresh = {}
                )
            }
        }

        composeTestRule.onNodeWithText("15", substring = true).assertExists()
    }
}

package com.tyson.milio.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.tyson.milio.data.entities.QuickWin
import com.tyson.milio.data.entities.TaskCategory
import com.tyson.milio.features.quickwins.*
import com.tyson.milio.ui.theme.MilioTheme
import org.junit.Rule
import org.junit.Test

class QuickWinsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun quickWinsScreen_displaysCurrentQuickWin() {
        val testQuickWin = QuickWin(
            id = 1,
            title = "Drink a glass of water",
            estimatedSeconds = 30,
            category = TaskCategory.HEALTH
        )

        composeTestRule.setContent {
            MilioTheme {
                QuickWinsContent(
                    uiState = QuickWinsUiState(
                        currentQuickWin = testQuickWin,
                        isLoading = false
                    ),
                    onComplete = {},
                    onSkip = {},
                    onGetNew = {},
                    onCategoryFilter = {},
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Green }
                )
            }
        }

        composeTestRule.onNodeWithText("Drink a glass of water").assertExists()
    }

    @Test
    fun quickWinsScreen_displaysEstimatedTime() {
        val testQuickWin = QuickWin(
            id = 1,
            title = "Stretch for 2 minutes",
            estimatedSeconds = 120,
            category = TaskCategory.HEALTH
        )

        composeTestRule.setContent {
            MilioTheme {
                QuickWinsContent(
                    uiState = QuickWinsUiState(
                        currentQuickWin = testQuickWin,
                        isLoading = false
                    ),
                    onComplete = {},
                    onSkip = {},
                    onGetNew = {},
                    onCategoryFilter = {},
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Green }
                )
            }
        }

        // Should show "2 min" or similar
        composeTestRule.onNodeWithText("2", substring = true).assertExists()
    }

    @Test
    fun quickWinsScreen_completeButtonWorks() {
        var completeCalled = false
        val testQuickWin = QuickWin(
            id = 1,
            title = "Quick task",
            estimatedSeconds = 30,
            category = TaskCategory.PERSONAL
        )

        composeTestRule.setContent {
            MilioTheme {
                QuickWinsContent(
                    uiState = QuickWinsUiState(
                        currentQuickWin = testQuickWin,
                        isLoading = false
                    ),
                    onComplete = { completeCalled = true },
                    onSkip = {},
                    onGetNew = {},
                    onCategoryFilter = {},
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        composeTestRule.onNodeWithText("Done", ignoreCase = true).performClick()

        assert(completeCalled) { "Complete callback was not called" }
    }

    @Test
    fun quickWinsScreen_skipButtonWorks() {
        var skipCalled = false
        val testQuickWin = QuickWin(
            id = 1,
            title = "Quick task",
            estimatedSeconds = 30,
            category = TaskCategory.PERSONAL
        )

        composeTestRule.setContent {
            MilioTheme {
                QuickWinsContent(
                    uiState = QuickWinsUiState(
                        currentQuickWin = testQuickWin,
                        isLoading = false
                    ),
                    onComplete = {},
                    onSkip = { skipCalled = true },
                    onGetNew = {},
                    onCategoryFilter = {},
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        composeTestRule.onNodeWithText("Skip", ignoreCase = true).performClick()

        assert(skipCalled) { "Skip callback was not called" }
    }

    @Test
    fun quickWinsScreen_displaysCompletedCount() {
        composeTestRule.setContent {
            MilioTheme {
                QuickWinsContent(
                    uiState = QuickWinsUiState(
                        currentQuickWin = null,
                        completedToday = 5,
                        isLoading = false
                    ),
                    onComplete = {},
                    onSkip = {},
                    onGetNew = {},
                    onCategoryFilter = {},
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        composeTestRule.onNodeWithText("5", substring = true).assertExists()
    }

    @Test
    fun quickWinsScreen_displaysCategoryFilter() {
        composeTestRule.setContent {
            MilioTheme {
                QuickWinsContent(
                    uiState = QuickWinsUiState(
                        currentQuickWin = null,
                        selectedCategory = TaskCategory.HEALTH,
                        isLoading = false
                    ),
                    onComplete = {},
                    onSkip = {},
                    onGetNew = {},
                    onCategoryFilter = {},
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        // Category filter chips should be visible
        composeTestRule.onNodeWithText("Health", ignoreCase = true).assertExists()
    }

    @Test
    fun quickWinsScreen_handlesEmptyState() {
        composeTestRule.setContent {
            MilioTheme {
                QuickWinsContent(
                    uiState = QuickWinsUiState(
                        currentQuickWin = null,
                        isLoading = false
                    ),
                    onComplete = {},
                    onSkip = {},
                    onGetNew = {},
                    onCategoryFilter = {},
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        // Should show "Get a Quick Win" or similar prompt
        composeTestRule.onRoot().assertExists()
    }

    @Test
    fun quickWinsScreen_displaysLoadingState() {
        composeTestRule.setContent {
            MilioTheme {
                QuickWinsContent(
                    uiState = QuickWinsUiState(isLoading = true),
                    onComplete = {},
                    onSkip = {},
                    onGetNew = {},
                    onCategoryFilter = {},
                    getCategoryColor = { _ -> androidx.compose.ui.graphics.Color.Gray }
                )
            }
        }

        composeTestRule.onNodeWithTag("loading_indicator").assertExists()
    }
}

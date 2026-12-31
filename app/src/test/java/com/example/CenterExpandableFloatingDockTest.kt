package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.ui.components.CenterExpandableFloatingDock
import com.example.ui.components.FloatingDockAction
import com.example.ui.theme.SoraiXTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CenterExpandableFloatingDockTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `dock starts collapsed with centered Home and toggles all items smoothly`() {
        var expanded by mutableStateOf(false)
        var activeAction by mutableStateOf(FloatingDockAction.HOME)

        composeRule.setContent {
            SoraiXTheme {
                Box(modifier = Modifier.width(400.dp)) {
                    CenterExpandableFloatingDock(
                        isExpanded = expanded,
                        activeAction = activeAction,
                        onHomeClick = { expanded = !expanded },
                        onActionClick = { activeAction = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_search").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_explore").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_library").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_profile").assertDoesNotExist()

        val collapsedHomeBounds = composeRule.onNodeWithTag("nav_home").getUnclippedBoundsInRoot()
        val collapsedCenterX = (collapsedHomeBounds.left.value + collapsedHomeBounds.right.value) / 2f

        // Expand dock by tapping Home
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_search").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_explore").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_library").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_profile").assertIsDisplayed()

        val expandedHomeBounds = composeRule.onNodeWithTag("nav_home").getUnclippedBoundsInRoot()
        val expandedCenterX = (expandedHomeBounds.left.value + expandedHomeBounds.right.value) / 2f
        assertEquals(collapsedCenterX, expandedCenterX, 1.5f)

        // Collapse dock back into circular Home button
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_search").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_explore").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_library").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_profile").assertDoesNotExist()
    }
}

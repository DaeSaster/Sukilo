package com.sukilo.pos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test

class LaunchTest {
    @get:Rule
    val screen = createAndroidComposeRule<MainActivity>()

    @Test
    fun previewSurvivesActivityRecreation() {
        screen.onNodeWithContentDescription("Sukilo").assertIsDisplayed()
        screen.activityRule.scenario.recreate()
        screen.onNodeWithText(screen.activity.getString(R.string.preview_detail))
            .performScrollTo()
            .assertIsDisplayed()
    }
}

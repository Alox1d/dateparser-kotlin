package com.example.dateparser

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReminderSessionTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun keepsTheEditedDraftAndSavedReminderWhenTheActivityIsRecreated() {
        val list = compose.onNode(hasScrollToIndexAction())
        val input = compose.onNodeWithTag("reminder_input")
        val preview = compose.onNodeWithTag("preview_reminder")
        val title = compose.onNodeWithTag("reminder_title")

        list.performScrollToNode(hasTestTag("reminder_input"))
        input.performTextReplacement("Take a break in 2 hours")
        list.performScrollToNode(hasTestTag("preview_reminder"))
        preview.performClick()
        list.performScrollToNode(hasTestTag("add_reminder"))
        compose.onNodeWithTag("add_reminder").performClick()
        list.performScrollToNode(hasText("Take a break"))
        compose.onNodeWithText("Take a break").assertIsDisplayed()

        list.performScrollToIndex(0)
        list.performScrollToNode(hasTestTag("reminder_input"))
        input.performTextReplacement("Call the dentist tomorrow at 9am")
        list.performScrollToNode(hasTestTag("preview_reminder"))
        preview.performClick()
        list.performScrollToNode(hasTestTag("reminder_title"))
        title.performTextReplacement("Dentist appointment")
        title.assertTextContains("Dentist appointment")

        compose.activityRule.scenario.recreate()

        list.performScrollToNode(hasTestTag("reminder_title"))
        title.assertTextContains("Dentist appointment")
        list.performScrollToNode(hasText("Take a break"))
        compose.onNodeWithText("Take a break").assertIsDisplayed()
    }
}

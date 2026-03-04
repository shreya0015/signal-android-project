/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.signalapp.tests

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.ActivityTestRule
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import com.signalapp.ui.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StarFeatureTest {

  @get:Rule
  val activityRule = ActivityTestRule(MainActivity::class.java)

  @Test
  fun starMessageAppearsInStarredList() {
    onView(withId(R.id.chat_list_recycler))  // replace with your chat list ID if needed
      .perform(click())

    onView(withContentDescription("Star message"))  // works if ID is missing
      .perform(click())

    onView(withText("Starred Messages"))  // adjust to match your menu/button text
      .perform(click())

    onView(withText("Hello World"))  // replace with actual message text you starred
      .check(matches(isDisplayed()))
  }
}
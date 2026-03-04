/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.example.signaltests

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.hamcrest.Matchers.allOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SnoozeFeatureTest {

  @get:Rule
  val activityRule = ActivityScenarioRule(MainActivity::class.java) // Signal main activity

  @Test
  fun testSnoozeNotifications() {
    // Step 1: Open settings
    onView(withContentDescription("More options")).perform(click()) // three-dot menu
    onView(withText("Settings")).perform(click())

    // Step 2: Open Notifications
    onView(withText("Notifications")).perform(click())

    // Step 3: Tap Snooze
    onView(withText("Snooze notifications")).perform(click())

    // Step 4: Pick a duration (e.g., 1 hour)
    onView(withText("1 hour")).perform(click())

    // Step 5: Confirm snooze
    onView(withText("OK")).perform(click())

    // Step 6: Verify Snooze enabled
    onView(allOf(withText("Snooze active"), isDisplayed()))
  }
}
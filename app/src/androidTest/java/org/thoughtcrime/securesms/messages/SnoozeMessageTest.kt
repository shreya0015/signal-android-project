//package org.thoughtcrime.securesms.messages
//
//import androidx.test.ext.junit.runners.AndroidJUnit4
//import androidx.test.rule.ActivityScenarioRule
//import androidx.test.espresso.Espresso.onView
//import androidx.test.espresso.action.ViewActions.longClick
//import androidx.test.espresso.matcher.ViewMatchers.withId
//import androidx.test.espresso.matcher.ViewMatchers.withText
//import androidx.test.espresso.assertion.ViewAssertions.matches
//import org.junit.Rule
//import org.junit.Test
//import org.junit.runner.RunWith
//
//@RunWith(AndroidJUnit4::class)
//class SnoozeMessageTest {
//
//  @get:Rule
//  val activityRule = ActivityScenarioRule(ChatActivity::class.java) // replace with actual chat activity
//
//  @Test
//  fun longPressMessage_showsRemindMeLaterOption() {
//    // Long press on a message (replace R.id.message_text with actual ID)
//    onView(withId(R.id.message_text))
//      .perform(longClick())
//
//    // Check that the "Remind Me Later" option appears
//    onView(withText("Remind Me Later"))
//      .check(matches(matches(isDisplayed())))
//  }
//}
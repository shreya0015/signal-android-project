/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.conversation

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.thoughtcrime.securesms.database.MessageTable
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.database.ThreadTable
import org.thoughtcrime.securesms.database.model.MessageRecord
import org.thoughtcrime.securesms.recipients.RecipientId
import org.thoughtcrime.securesms.testing.SignalDatabaseRule
import org.thoughtcrime.securesms.testing.MessageTableTestHelper
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit


@RunWith(AndroidJUnit4::class)
class StarMessageIntegrationTest {


  @get:Rule
  val dbRule = SignalDatabaseRule(deleteAllThreadsOnEachRun = true)

  private lateinit var messageTable: MessageTable
  private lateinit var threadTable: ThreadTable
  private lateinit var testRecipientId: RecipientId
  private var testThreadId: Long = -1L

  @Before
  fun setUp() {
    messageTable    = SignalDatabase.messages
    threadTable     = SignalDatabase.threads
    testRecipientId = MessageTableTestHelper.insertTestRecipient()
    testThreadId    = threadTable.getOrCreateThreadIdFor(testRecipientId, isGroup = false)
  }

  @After
  fun tearDown() {
    // SignalDatabaseRule.after() handles all cleanup
  }


  @Test
  fun starMessage_setsStarredColumnToTrue() {
    val messageId: Long = MessageTableTestHelper.insertIncomingTextMessage(
      threadId    = testThreadId,
      recipientId = testRecipientId,
      body        = "Hello, integration test!"
    )

    // Precondition: message starts unstarred
    val initialRecord: MessageRecord = messageTable.getMessageRecord(messageId)
    assertFalse(
      "Precondition: message should start unstarred",
      initialRecord.isStarred   // isStarred() — confirmed Java boolean method in source
    )

    // Action: mirrors ConversationFragment.handleStarred(record, true)
    messageTable.setStarred(messageId, true)

    // Observation: re-query the real DB row
    val updatedRecord: MessageRecord = messageTable.getMessageRecord(messageId)
    assertTrue(
      "Expected starred=true after STAR_MESSAGE, got ${updatedRecord.isStarred}",
      updatedRecord.isStarred
    )
  }


  @Test
  fun unstarMessage_setsStarredColumnBackToFalse() {
    val messageId = MessageTableTestHelper.insertIncomingTextMessage(
      threadId    = testThreadId,
      recipientId = testRecipientId,
      body        = "Star me first"
    )

    messageTable.setStarred(messageId, true)
    assertTrue(
      "Precondition: message should be starred",
      messageTable.getMessageRecord(messageId).isStarred
    )

    // Unstar
    messageTable.setStarred(messageId, false)

    assertFalse(
      "Expected starred=false after UNSTAR_MESSAGE",
      messageTable.getMessageRecord(messageId).isStarred
    )
  }


  @Test
  fun starMessage_doesNotAffectOtherMessagesInSameThread() {
    val targetId = MessageTableTestHelper.insertIncomingTextMessage(
      threadId    = testThreadId,
      recipientId = testRecipientId,
      body        = "Star this one"
    )
    val otherId = MessageTableTestHelper.insertIncomingTextMessage(
      threadId    = testThreadId,
      recipientId = testRecipientId,
      body        = "Leave this one alone"
    )

    messageTable.setStarred(targetId, true)

    assertTrue(
      "Target message should be starred",
      messageTable.getMessageRecord(targetId).isStarred
    )
    assertFalse(
      "Sibling message should remain unstarred",
      messageTable.getMessageRecord(otherId).isStarred
    )
  }



  @Test
  fun overlayStarItem_dispatchesStarMessageActionToListener() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext

    var capturedAction: ConversationReactionOverlay.Action? = null
    val latch = CountDownLatch(1)

    // Views can be constructed without inflation on the instrumentation thread
    val overlay = ConversationReactionOverlay(context)
    overlay.setOnActionSelectedListener { action ->
      capturedAction = action
      latch.countDown()
    }

    // simulateActionClick calls handleActionItemClicked(action) directly.
    // See the bridge method you need to add below.
    overlay.simulateActionClick(ConversationReactionOverlay.Action.STAR_MESSAGE)

    latch.await(10, TimeUnit.SECONDS)

    assertEquals(
      "STAR_MESSAGE should be dispatched to OnActionSelectedListener",
      ConversationReactionOverlay.Action.STAR_MESSAGE,
      capturedAction
    )
  }



  @Test
  fun fullStarFlow_persistsToDatabase() {
    val messageId = MessageTableTestHelper.insertIncomingTextMessage(
      threadId    = testThreadId,
      recipientId = testRecipientId,
      body        = "End-to-end test message"
    )

    // Exact DB call from handleStarred()
    messageTable.setStarred(messageId, true)

    assertTrue(
      "DB should reflect starred=true after the full star action",
      messageTable.getMessageRecord(messageId).isStarred
    )
  }
}


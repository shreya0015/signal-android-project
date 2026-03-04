/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.jobs

import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isGreaterThan
import assertk.assertions.isNotNull
import assertk.assertions.isTrue
import org.junit.Rule
import org.junit.Test
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.database.model.MessageRecord
import org.thoughtcrime.securesms.testing.MessageTableTestHelper
import org.thoughtcrime.securesms.testing.SignalActivityRule

/**
 * Integration tests for [SnoozeReminderJob].
 *
 * Runs against the real in-memory Signal database provided by
 * [SignalActivityRule]. The job's [run] method is called directly.
 *
 * We do NOT mock AppDependencies or AppForegroundObserver here —
 * SignalActivityRule already initialises AppDependencies with a real
 * provider, and mocking its lazy-delegate properties via mockkObject
 * causes the same "Missing mocked calls" crash seen in plain unit tests.
 *
 * Notification-side-effect assertions are therefore omitted from this
 * file; they would require a custom Provider stub wired into
 * AppDependencies.init() before SignalActivityRule runs, which is
 * out of scope. DB-state assertions are the primary value here.
 */
class SnoozeReminderJobIntegrationTest {

  @get:Rule
  val harness = SignalActivityRule()

  // ---------------------------------------------------------------------------
  // DB state after a successful snooze reminder fires
  // ---------------------------------------------------------------------------

  @Test
  fun givenSnoozedMessage_whenJobRuns_thenMessageExistsInDatabase() {
    val (messageId, _) = insertTestMessage()

    SnoozeReminderJob.create(messageId = messageId, delay = 0L).run()

    val record = SignalDatabase.messages.getMessageRecordOrNull(messageId)
    assertThat(record).isNotNull<MessageRecord>()
  }

  @Test
  fun givenSnoozedMessage_whenJobRuns_thenMessageIsMarkedUnread() {
    val (messageId, _) = insertTestMessage()

    SnoozeReminderJob.create(messageId = messageId, delay = 0L).run()

    assertThat(queryReadFlag(messageId) == 0).isTrue()
  }

  @Test
  fun givenSnoozedMessage_whenJobRuns_thenNotifiedFlagReset() {
    val (messageId, _) = insertTestMessage()

    SnoozeReminderJob.create(messageId = messageId, delay = 0L).run()

    val notifiedValue = SignalDatabase.rawDatabase
      .query("SELECT notified FROM message WHERE _id = ?", arrayOf(messageId.toString()))
      .use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else -1 }
    assertThat(notifiedValue == 0).isTrue()
  }

  @Test
  fun givenSnoozedMessage_whenJobRuns_thenDateReceivedIsUpdatedToNow() {
    val (messageId, _) = insertTestMessage()
    val beforeRun = System.currentTimeMillis()

    SnoozeReminderJob.create(messageId = messageId, delay = 0L).run()

    val dateReceived = SignalDatabase.rawDatabase
      .query("SELECT date_received FROM message WHERE _id = ?", arrayOf(messageId.toString()))
      .use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else -1L }
    assertThat(dateReceived).isGreaterThan(beforeRun - 1)
  }

  @Test
  fun givenSnoozedMessage_whenJobRuns_thenThreadUnreadCountIncremented() {
    val (messageId, threadId) = insertTestMessage()

    assertThat(queryThreadUnreadCount(threadId) == 0).isTrue()

    SnoozeReminderJob.create(messageId = messageId, delay = 0L).run()

    assertThat(queryThreadUnreadCount(threadId)).isGreaterThan(0)
  }

  @Test
  fun givenSnoozedMessage_whenJobRuns_thenNotifiedTimestampReset() {
    val (messageId, _) = insertTestMessage()

    SnoozeReminderJob.create(messageId = messageId, delay = 0L).run()

    val notifiedTimestamp = SignalDatabase.rawDatabase
      .query("SELECT notified_timestamp FROM message WHERE _id = ?", arrayOf(messageId.toString()))
      .use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else -1L }
    assertThat(notifiedTimestamp == 0L).isTrue()
  }

  // ---------------------------------------------------------------------------
  // Robustness / edge cases
  // ---------------------------------------------------------------------------

  @Test
  fun givenMessageDeletedBeforeJobRuns_whenJobRuns_thenResultIsFailure() {
    val (messageId, _) = insertTestMessage()
    SignalDatabase.messages.deleteMessage(messageId)

    val result = SnoozeReminderJob.create(messageId = messageId, delay = 0L).run()

    assertThat(result.isFailure).isTrue()
  }

  @Test
  fun givenTwoSnoozeJobsForDifferentMessages_whenBothRun_thenBothMessagesMarkedUnread() {
    val (messageId1, _) = insertTestMessage(body = "First snooze", phone = "+15550000001")
    val (messageId2, _) = insertTestMessage(body = "Second snooze", phone = "+15550000002")

    SnoozeReminderJob.create(messageId = messageId1, delay = 0L).run()
    SnoozeReminderJob.create(messageId = messageId2, delay = 0L).run()

    assertThat(queryReadFlag(messageId1) == 0).isTrue()
    assertThat(queryReadFlag(messageId2) == 0).isTrue()
  }

  // ---------------------------------------------------------------------------
  // Raw DB helpers
  // ---------------------------------------------------------------------------

  private fun queryReadFlag(messageId: Long): Int =
    SignalDatabase.rawDatabase
      .query("SELECT read FROM message WHERE _id = ?", arrayOf(messageId.toString()))
      .use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else -1 }

  private fun queryThreadUnreadCount(threadId: Long): Int =
    SignalDatabase.rawDatabase
      .query("SELECT unread_count FROM thread WHERE _id = ?", arrayOf(threadId.toString()))
      .use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else -1 }

  private fun insertTestMessage(
    body: String  = "Integration test message",
    phone: String = "+15550000000"
  ): Pair<Long, Long> {
    val recipientId = MessageTableTestHelper.insertTestRecipient(phone)
    val threadId = SignalDatabase.threads.getOrCreateThreadIdFor(
      org.thoughtcrime.securesms.recipients.Recipient.resolved(recipientId)
    )
    val messageId = MessageTableTestHelper.insertIncomingTextMessage(
      threadId    = threadId,
      recipientId = recipientId,
      body        = body
    )
    return messageId to threadId
  }
}
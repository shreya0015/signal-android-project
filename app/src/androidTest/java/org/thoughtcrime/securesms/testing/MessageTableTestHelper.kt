/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.testing

import android.content.ContentValues
import org.thoughtcrime.securesms.database.MessageTable
import org.thoughtcrime.securesms.database.RecipientTable
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.recipients.RecipientId

/**
 * Test-only helpers for inserting minimal rows into the in-memory database
 * without going through Signal's full job/queue pipeline.
 *
 * Column names verified against the source in the reference file:
 *   RecipientTable.E164           (line 2612  — NOT "PHONE", which doesn't exist)
 *   MessageTable.FROM_RECIPIENT_ID (line 7582)
 *   MessageTable.TO_RECIPIENT_ID   (line 7584)
 *   MessageTable.DATE_SENT         (line 7575)
 *   MessageTable.DATE_RECEIVED     (line 7576)
 *   MessageTable.DATE_SERVER       (line 7578)
 *   MessageTable.THREAD_ID         (line 7579)
 *   MessageTable.READ              (line 7580)
 *   MessageTable.BODY              (line 7581)
 *   MessageTable.TYPE              (line 7577)
 *   MessageTable.STARRED           (line 7633)
 */
object MessageTableTestHelper {

  /**
   * Inserts a bare-minimum recipient row and returns its [RecipientId].
   *
   * Uses RecipientTable.E164 (confirmed column name from source line 2612).
   * RecipientTable.REGISTERED stores a [RegisteredState] int — 0 = UNKNOWN,
   * which avoids triggering any network-side effects.
   */
  fun insertTestRecipient(e164: String = "+15550001111"): RecipientId {
    val db = SignalDatabase.rawDatabase
    val values = ContentValues().apply {
      put(RecipientTable.E164, e164)          // E164, not PHONE
      put(RecipientTable.REGISTERED, 0)       // 0 = RegisteredState.UNKNOWN
    }
    val rowId = db.insert(RecipientTable.TABLE_NAME, null, values)
    check(rowId != -1L) { "Failed to insert test recipient" }
    return RecipientId.from(rowId)
  }

  /**
   * Inserts a minimal incoming message row and returns its row ID.
   *
   * TO_RECIPIENT_ID is set to the same recipient as FROM_RECIPIENT_ID because
   * the FK constraint requires a valid recipient ID — use the test recipient
   * as a stand-in for "self" since we don't need a real self-recipient for
   * these DB-layer tests.
   *
   * @param starred  Initial starred state; defaults to false (0).
   */
  fun insertIncomingTextMessage(
    threadId    : Long,
    recipientId : RecipientId,
    body        : String,
    starred     : Boolean = false
  ): Long {
    val db  = SignalDatabase.rawDatabase
    val now = System.currentTimeMillis()

    val values = ContentValues().apply {
      put(MessageTable.THREAD_ID,         threadId)
      put(MessageTable.FROM_RECIPIENT_ID, recipientId.toLong())
      put(MessageTable.TO_RECIPIENT_ID,   recipientId.toLong()) // stand-in for self
      put(MessageTable.DATE_SENT,         now)
      put(MessageTable.DATE_RECEIVED,     now)
      put(MessageTable.DATE_SERVER,       now)
      put(MessageTable.BODY,              body)
      put(MessageTable.READ,              0)
      put(MessageTable.TYPE,              0)    // 0 = standard incoming
      put(MessageTable.STARRED,           if (starred) 1 else 0)
    }

    val rowId = db.insert(MessageTable.TABLE_NAME, null, values)
    check(rowId != -1L) { "Failed to insert test message" }
    return rowId
  }
}
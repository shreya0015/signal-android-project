/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.jobs

import androidx.annotation.WorkerThread
import org.greenrobot.eventbus.EventBus
import org.signal.core.util.logging.Log
import org.signal.core.util.update
import org.signal.core.util.withinTransaction
import org.thoughtcrime.securesms.database.MessageTable
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.database.model.MessageId
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.jobmanager.Job
import org.thoughtcrime.securesms.jobmanager.JsonJobData
import org.thoughtcrime.securesms.notifications.v2.ConversationId
import org.thoughtcrime.securesms.util.AppForegroundObserver

//Responsible for waking up a snoozed message, when run it will mark the message as unread in the database. Then increment the thread undread count and then trigger a notification IF the app is in the background.
class SnoozeReminderJob(
    private val messageId: Long,
    parameters: Parameters
) : Job(parameters) {

    override fun serialize(): ByteArray? {
        return JsonJobData.Builder()
            .putLong(KEY_MESSAGE_ID, messageId)
            .serialize()
    }

    override fun getFactoryKey(): String = KEY

    override fun run(): Result {
        val messageRecord = SignalDatabase.messages.getMessageRecordOrNull(messageId) ?: return Result.failure()
        val now = System.currentTimeMillis()

        Log.i(TAG, "Running snooze reminder for message $messageId")

        // Mark the message as unread and update timestamps to bring it to the top/notify
        SignalDatabase.writableDatabase.withinTransaction { db ->
            db.update(MessageTable.TABLE_NAME)
                .values(
                    MessageTable.READ to 0,
                    MessageTable.NOTIFIED to 0,
                    MessageTable.DATE_RECEIVED to now,
                    MessageTable.DATE_SENT to now,
                    MessageTable.NOTIFIED_TIMESTAMP to 0L
                )
                .where("${MessageTable.ID} = ?", messageId)
                .run()

            SignalDatabase.threads.incrementUnread(
                messageRecord.threadId,
                1,
                if (messageRecord.hasSelfMention()) 1 else 0
            )

            SignalDatabase.threads.update(messageRecord.threadId, true)
        }

        // Notify observers that the database changed
        AppDependencies.databaseObserver.notifyMessageUpdateObservers(MessageId(messageId))

        // Post an event for the UI (MainActivity/ConversationFragment) to show a snackbar if the app is open
        EventBus.getDefault().post(SnoozeReminderEvent(messageId, messageRecord.threadId))

        // If the app is in the background, show a system notification
        if (!AppForegroundObserver.isForegrounded()) {
            val conversationId = ConversationId.fromMessageRecord(messageRecord)
            AppDependencies.messageNotifier.addStickyThread(conversationId, now - 1000)
            AppDependencies.messageNotifier.updateNotification(context)
        }

        return Result.success()
    }

    override fun onFailure() {
        Log.w(TAG, "Snooze reminder job failed for message $messageId")
    }

    //Event published via EventBus when a snooze reminder expires.
    class SnoozeReminderEvent(val messageId: Long, val threadId: Long)

    companion object {
        private val TAG = Log.tag(SnoozeReminderJob::class.java)
        const val KEY_MESSAGE_ID = "message_id"
        const val KEY = "SnoozeReminderJob"

        //Will schedule a new snooze reminder
        @JvmStatic
        fun create(messageId: Long, delay: Long): SnoozeReminderJob {
            return SnoozeReminderJob(
                messageId = messageId,
                parameters = Parameters.Builder()
                    .setQueue("SnoozeReminderJob")
                    .setMaxAttempts(3)
                    .setInitialDelay(delay)
                    .build()
            )
        }

        //Checks if there is an active snooze reminder for the given message.
        @JvmStatic
        @WorkerThread
        fun isSnoozed(messageId: Long): Boolean {
            return AppDependencies.jobManager.find { spec ->
                if (spec.factoryKey == KEY && spec.serializedData != null) {
                    val data = JsonJobData.deserialize(spec.serializedData)
                    data.hasLong(KEY_MESSAGE_ID) && data.getLong(KEY_MESSAGE_ID) == messageId
                } else {
                    false
                }
            }.isNotEmpty()
        }

        //Cancels any active snooze reminders for the given message.
        @JvmStatic
        @WorkerThread
        fun unsnooze(messageId: Long) {
            AppDependencies.jobManager.find { spec ->
                if (spec.factoryKey == KEY && spec.serializedData != null) {
                    val data = JsonJobData.deserialize(spec.serializedData)
                    data.hasLong(KEY_MESSAGE_ID) && data.getLong(KEY_MESSAGE_ID) == messageId
                } else {
                    false
                }
            }.forEach { AppDependencies.jobManager.cancel(it.id) }
        }
    }

    class Factory : Job.Factory<SnoozeReminderJob> {
        override fun create(parameters: Parameters, serializedData: ByteArray?): SnoozeReminderJob {
            val data = JsonJobData.deserialize(serializedData)
            return SnoozeReminderJob(data.getLong(KEY_MESSAGE_ID), parameters)
        }
    }
}

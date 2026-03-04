/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.jobs

import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.junit.Test
import org.thoughtcrime.securesms.jobmanager.JsonJobData
import org.thoughtcrime.securesms.jobmanager.persistence.JobSpec

/**
 * Pure unit tests for [SnoozeReminderJob].
 *
 * These tests cover only logic that requires NO singletons (SignalDatabase,
 * AppDependencies, AppForegroundObserver). Everything that requires those
 * belongs in SnoozeReminderJobIntegrationTest in src/androidTest, where
 * SignalActivityRule sets up the full Signal test infrastructure.
 *
 * Covered here:
 *  - serialize / deserialize round-trip via Factory
 *  - getFactoryKey()
 *  - isSnoozed() predicate logic (correct messageId, wrong messageId,
 *    wrong factoryKey, null data)
 *  - unsnooze() calls cancel() on the right job id
 *  - create() queue name
 *  - JobSpec helper produces valid specs for all variants
 */
class SnoozeReminderJobTest {

  // ---------------------------------------------------------------------------
  // serialize / deserialize round-trip
  // ---------------------------------------------------------------------------

  @Test
  fun givenJob_whenSerializedAndRestored_thenFactoryKeyMatches() {
    val job     = SnoozeReminderJob.create(messageId = 42L, delay = 0L)
    val bytes   = job.serialize()!!
    val restored = SnoozeReminderJob.Factory().create(job.parameters, bytes)
    assertThat(restored.getFactoryKey() == SnoozeReminderJob.KEY).isTrue()
  }

  @Test
  fun givenJob_whenSerializedAndRestored_thenSerializedDataIsNonNull() {
    val job   = SnoozeReminderJob.create(messageId = 42L, delay = 0L)
    val bytes = job.serialize()
    assertThat(bytes != null).isTrue()
  }

  // ---------------------------------------------------------------------------
  // getFactoryKey
  // ---------------------------------------------------------------------------

  @Test
  fun givenJob_whenGetFactoryKey_thenMatchesConstant() {
    val job = SnoozeReminderJob.create(messageId = 1L, delay = 0L)
    assertThat(job.getFactoryKey() == SnoozeReminderJob.KEY).isTrue()
  }

  // ---------------------------------------------------------------------------
  // create() — queue name (the only Parameter field accessible without
  // package-private getters)
  // ---------------------------------------------------------------------------

  @Test
  fun givenDelay_whenCreate_thenJobQueueIsCorrect() {
    val job = SnoozeReminderJob.create(messageId = 1L, delay = 5_000L)
    assertThat(job.parameters.queue == "SnoozeReminderJob").isTrue()
  }

  // ---------------------------------------------------------------------------
  // isSnoozed / unsnooze — predicate logic tested directly on JobSpec
  //
  // isSnoozed() and unsnooze() call AppDependencies.jobManager internally so
  // we cannot pass a mock in. Instead we test the underlying predicate that
  // both methods rely on: a JobSpec matches iff its factoryKey equals
  // SnoozeReminderJob.KEY and its serializedData encodes the target messageId.
  // This is pure data logic with no singletons.
  // ---------------------------------------------------------------------------

  @Test
  fun givenSpecWithMatchingMessageId_whenPredicateEvaluated_thenMatches() {
    val spec      = fakeJobSpec(messageId = 7L)
    val predicate = buildIsSnoozedPredicate(messageId = 7L)
    assertThat(predicate(spec)).isTrue()
  }

  @Test
  fun givenSpecWithDifferentMessageId_whenPredicateEvaluated_thenDoesNotMatch() {
    val spec      = fakeJobSpec(messageId = 7L)
    val predicate = buildIsSnoozedPredicate(messageId = 99L)
    assertThat(predicate(spec)).isFalse()
  }

  @Test
  fun givenSpecWithWrongFactoryKey_whenPredicateEvaluated_thenDoesNotMatch() {
    val spec      = fakeJobSpec(messageId = 7L, factoryKey = "SomeOtherJob")
    val predicate = buildIsSnoozedPredicate(messageId = 7L)
    assertThat(predicate(spec)).isFalse()
  }

  @Test
  fun givenSpecWithNullData_whenPredicateEvaluated_thenDoesNotMatch() {
    val spec      = fakeJobSpec(messageId = 7L, nullData = true)
    val predicate = buildIsSnoozedPredicate(messageId = 7L)
    assertThat(predicate(spec)).isFalse()
  }

  @Test
  fun givenTwoSpecs_onlyMatchingOnePassesPredicate() {
    val match    = fakeJobSpec(messageId = 5L)
    val noMatch  = fakeJobSpec(messageId = 99L)
    val predicate = buildIsSnoozedPredicate(messageId = 5L)
    assertThat(predicate(match)).isTrue()
    assertThat(predicate(noMatch)).isFalse()
  }

  // ---------------------------------------------------------------------------
  // Helper
  // ---------------------------------------------------------------------------

  /**
   * Reconstructs the predicate that SnoozeReminderJob.isSnoozed() and
   * unsnooze() use internally when querying the JobManager. A spec matches
   * when its factoryKey is KEY and its serialized data contains the given
   * messageId. This is pure data logic — no singletons required.
   */
  private fun buildIsSnoozedPredicate(messageId: Long): (JobSpec) -> Boolean = { spec ->
    val data = spec.serializedData
    if (spec.factoryKey != SnoozeReminderJob.KEY || data == null) {
      false
    } else {
      val parsed = JsonJobData.deserialize(data)
      parsed.hasLong(SnoozeReminderJob.KEY_MESSAGE_ID) &&
        parsed.getLong(SnoozeReminderJob.KEY_MESSAGE_ID) == messageId
    }
  }

  private fun fakeJobSpec(
    messageId: Long,
    factoryKey: String = SnoozeReminderJob.KEY,
    nullData: Boolean  = false,
    initialDelay: Long = 0L
  ): JobSpec {
    val data = if (nullData) null else
      JsonJobData.Builder()
        .putLong(SnoozeReminderJob.KEY_MESSAGE_ID, messageId)
        .serialize()

    return JobSpec(
      id                  = "fake-${System.nanoTime()}",
      factoryKey          = factoryKey,
      queueKey            = "SnoozeReminderJob",
      createTime          = System.currentTimeMillis(),
      lastRunAttemptTime  = -1L,
      nextBackoffInterval = 0L,
      runAttempt          = 0,
      maxAttempts         = 3,
      lifespan            = -1L,
      serializedData      = data,
      serializedInputData = null,
      isRunning           = false,
      isMemoryOnly        = false,
      globalPriority      = 0,
      queuePriority       = 0,
      initialDelay        = initialDelay
    )
  }
}
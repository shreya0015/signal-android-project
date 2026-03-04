///*
// * Copyright 2026 Signal Messenger, LLC
// * SPDX-License-Identifier: AGPL-3.0-only
// */
//
//package org.thoughtcrime.securesms.jobs
//
//import androidx.test.ext.junit.runners.AndroidJUnit4
//import androidx.test.core.app.ApplicationProvider
//import androidx.work.WorkManager
//import androidx.work.testing.TestListenableWorkerBuilder
//import org.junit.Test
//import org.junit.runner.RunWith
//import org.junit.Assert.assertTrue
//
////@RunWith(AndroidJUnit4::class)
//class SnoozeJobTest {
//
//  @Test
//  fun reminderJob_schedulesCorrectly() {
//    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
//    val workManager = WorkManager.getInstance(context)
//
//    // Create a test worker (replace SnoozeWorker with actual worker)
//    val worker = TestListenableWorkerBuilder<SnoozeWorker>(context).build()
//
//    val result = worker.startWork().get()
//    assertTrue(result is androidx.work.ListenableWorker.Result.Success)
//  }
//}
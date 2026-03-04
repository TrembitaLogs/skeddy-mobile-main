package com.skeddy.main.data.remote

import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

class LogoutEventManagerTest {

    private lateinit var logoutEventManager: LogoutEventManager

    @Before
    fun setup() {
        logoutEventManager = LogoutEventManager()
    }

    @Test
    fun `requestLogout emits event to active collector`() = runBlocking {
        val result = withTimeoutOrNull(1000) {
            val deferred = async {
                logoutEventManager.logoutEvent.first()
            }
            yield()
            logoutEventManager.requestLogout()
            deferred.await()
        }
        assertNotNull("Logout event should be emitted", result)
    }

    @Test
    fun `multiple requestLogout calls emit multiple events`() = runBlocking {
        val events = mutableListOf<Unit>()
        val collectJob = launch {
            logoutEventManager.logoutEvent.collect { events.add(it) }
        }
        yield()

        logoutEventManager.requestLogout()
        yield()
        logoutEventManager.requestLogout()
        yield()

        assertEquals(2, events.size)
        collectJob.cancel()
    }

    @Test
    fun `logoutEvent is shared flow that supports multiple collectors`() = runBlocking {
        val events1 = mutableListOf<Unit>()
        val events2 = mutableListOf<Unit>()

        val job1 = launch { logoutEventManager.logoutEvent.collect { events1.add(it) } }
        val job2 = launch { logoutEventManager.logoutEvent.collect { events2.add(it) } }
        yield()

        logoutEventManager.requestLogout()
        yield()

        assertEquals(1, events1.size)
        assertEquals(1, events2.size)
        job1.cancel()
        job2.cancel()
    }
}

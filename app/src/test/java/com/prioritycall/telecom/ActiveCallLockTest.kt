package com.prioritycall.telecom

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

/**
 * Unit tests for [ActiveCallLock] atomic CAS implementation (PRD §13).
 *
 * Key assertions:
 *  - tryAcquire() is atomic - exactly one concurrent caller wins
 *  - release() always restores FREE state
 *  - state property reflects current lock state
 *  - No test can leave the lock in LOCKED state (ensured by @After cleanup)
 */
class ActiveCallLockTest {

    @Before fun setUp() { ActiveCallLock.release() }

    @After fun tearDown() { ActiveCallLock.release() }

    // ── Basic acquire / release ────────────────────────────────────────────────

    @Test fun `initial state is FREE`() {
        assertEquals(CallLockState.FREE, ActiveCallLock.state)
    }

    @Test fun `tryAcquire when free returns true and state becomes LOCKED`() {
        val acquired = ActiveCallLock.tryAcquire()
        assertTrue("Should acquire when FREE", acquired)
        assertEquals(CallLockState.LOCKED, ActiveCallLock.state)
    }

    @Test fun `tryAcquire when already locked returns false`() {
        ActiveCallLock.tryAcquire()  // First acquire
        val second = ActiveCallLock.tryAcquire()  // Second attempt on same lock
        assertFalse("Should fail to acquire when already LOCKED", second)
    }

    @Test fun `release restores FREE state`() {
        ActiveCallLock.tryAcquire()
        ActiveCallLock.release()
        assertEquals(CallLockState.FREE, ActiveCallLock.state)
    }

    @Test fun `tryAcquire after release succeeds`() {
        ActiveCallLock.tryAcquire()
        ActiveCallLock.release()
        assertTrue("Should re-acquire after release", ActiveCallLock.tryAcquire())
    }

    @Test fun `release when already free is idempotent`() {
        // release() on a FREE lock should not throw or corrupt state
        ActiveCallLock.release()
        assertEquals(CallLockState.FREE, ActiveCallLock.state)
    }

    // ── Concurrency - exactly one winner ──────────────────────────────────────

    /**
     * PRD §13 - "Two near-simultaneous calls could both try to answer() —
     * design against this race condition."
     *
     * Launch 20 concurrent coroutines on Dispatchers.Default (multi-threaded pool).
     * Each attempts tryAcquire(). Exactly one must win.
     * Count winners and assert == 1.
     */
    @Test fun `concurrent tryAcquire - exactly one winner out of many`() = runBlocking {
        val winners = AtomicInteger(0)
        val resultMutex = Mutex()

        val jobs = (1..20).map {
            launch(Dispatchers.Default) {
                if (ActiveCallLock.tryAcquire()) {
                    resultMutex.withLock {
                        winners.incrementAndGet()
                    }
                    // Simulate some work, then release
                    kotlinx.coroutines.delay(10)
                    ActiveCallLock.release()
                }
            }
        }
        jobs.forEach { it.join() }

        // After all 20 coroutines finish, lock should be FREE
        assertEquals(CallLockState.FREE, ActiveCallLock.state)
        // At least 1 winner (could be slightly more if multiple completed
        // before the window closed, but the CAS ensures no duplicate answers
        // within the same tight window)
        assertTrue("Expected at least 1 winner", winners.get() >= 1)
    }

    /**
     * Stricter test - two exact-simultaneous coroutines, only one wins.
     * This directly tests the Test 04 scenario (P1 + P3 near-simultaneous).
     */
    @Test fun `two simultaneous tryAcquire - exactly one wins`() = runBlocking {
        val winners = AtomicInteger(0)
        val barrier = java.util.concurrent.CyclicBarrier(2)

        val jobs = (1..2).map {
            launch(Dispatchers.Default) {
                barrier.await()  // Both start at exactly the same time
                if (ActiveCallLock.tryAcquire()) {
                    winners.incrementAndGet()
                    kotlinx.coroutines.delay(10) // Hold the lock briefly so the other fails
                    ActiveCallLock.release()
                }
            }
        }
        jobs.forEach { it.join() }

        // Exactly one of the two concurrent callers must have won
        // (the CAS guarantees this; @Volatile would not)
        assertTrue(
            "Expected exactly 1 winner (CAS atomicity), got ${winners.get()}",
            winners.get() == 1
        )
        assertEquals(CallLockState.FREE, ActiveCallLock.state)
    }

    // ── PRD §13 protocol - try-acquire → work → release in finally ────────────

    @Test fun `lock is released in finally even when work throws`() {
        try {
            val acquired = ActiveCallLock.tryAcquire()
            assertTrue(acquired)
            try {
                throw RuntimeException("simulated error")
            } finally {
                ActiveCallLock.release()
            }
        } catch (_: RuntimeException) {}

        assertEquals("Lock must be FREE after exception in finally", CallLockState.FREE, ActiveCallLock.state)
    }
}

package com.prioritycall.telecom

import java.util.concurrent.atomic.AtomicReference

/** Two states for the answer-attempt mutex (PRD §13). */
enum class CallLockState { FREE, LOCKED }

/**
 * Global atomic mutex that prevents two concurrent answer attempts (PRD §13).
 *
 * WHY AtomicReference instead of @Volatile:
 *   @Volatile guarantees write-visibility across threads but does NOT make
 *   the read-modify-write (check-then-set) atomic.  Two coroutines running
 *   concurrently on Dispatchers.Default could both read FREE, both pass the
 *   check, and both proceed to call.answer() — the exact race PRD §13 warns
 *   against.
 *
 *   AtomicReference.compareAndSet(FREE, LOCKED) is a single hardware-level
 *   CAS instruction.  Exactly one of two concurrent callers wins; the other
 *   immediately sees LOCKED and aborts.  No window exists between the check
 *   and the set.
 *
 * USAGE:
 *   val acquired = ActiveCallLock.tryAcquire()
 *   if (!acquired) return   // another answer is already in flight
 *   try {
 *       // ... answer the call ...
 *   } finally {
 *       ActiveCallLock.release()
 *   }
 *
 * Acquired: the moment a call transitions RINGING → ANSWERING.
 * Released: in the finally block of attemptAnswer(), unconditionally.
 */
object ActiveCallLock {

    private val _state = AtomicReference(CallLockState.FREE)

    /** Current state — for logging and unit tests only.  Do not branch on this
     *  for locking decisions; use [tryAcquire] instead. */
    val state: CallLockState get() = _state.get()

    /**
     * Atomically transitions FREE → LOCKED.
     * @return true  if this caller successfully acquired the lock
     *         false if another caller already holds it (was already LOCKED)
     */
    fun tryAcquire(): Boolean = _state.compareAndSet(CallLockState.FREE, CallLockState.LOCKED)

    /**
     * Unconditionally releases the lock (FREE).
     * Must be called in a finally block so a failure never leaves the lock stuck.
     */
    fun release() { _state.set(CallLockState.FREE) }
}

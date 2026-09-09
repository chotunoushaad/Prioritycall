package com.prioritycall.domain

import com.prioritycall.data.db.dao.AutoAnswerConfigDao
import com.prioritycall.data.db.dao.TrustedContactDao
import com.prioritycall.data.db.entity.AutoAnswerConfigEntity
import com.prioritycall.data.db.entity.TrustedContactEntity
import com.prioritycall.data.repository.AutoAnswerConfigRepository
import com.prioritycall.data.repository.TrustedContactRepository
import com.prioritycall.util.PhoneNumberUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// ─── Fake DAOs ────────────────────────────────────────────────────────────────
// Repositories are concrete classes that take DAO interfaces.
// We supply fake DAO implementations — no Mockito needed.

private class FakeAutoAnswerConfigDao(
    private var config: AutoAnswerConfigEntity = AutoAnswerConfigEntity()
) : AutoAnswerConfigDao {
    override suspend fun getConfig(): AutoAnswerConfigEntity = config
    override fun getConfigFlow(): Flow<AutoAnswerConfigEntity?> = flowOf(config)
    override suspend fun upsertConfig(config: AutoAnswerConfigEntity) { this.config = config }
}

private class FakeTrustedContactDao(
    private val contact: TrustedContactEntity? = null
) : TrustedContactDao {
    private val list = listOfNotNull(contact)

    override fun getAllContactsFlow(): Flow<List<TrustedContactEntity>> = flowOf(list)
    override suspend fun getEnabledContacts(): List<TrustedContactEntity> =
        list.filter { it.autoAnswerEnabled }
    override suspend fun getAllContacts(): List<TrustedContactEntity> = list
    override fun getEnabledCountFlow(): Flow<Int> = flowOf(list.count { it.autoAnswerEnabled })
    override suspend fun upsert(contact: TrustedContactEntity) {}
    override suspend fun delete(contact: TrustedContactEntity) {}
    override suspend fun setEnabled(id: String, enabled: Boolean, now: Long) {}
    override suspend fun setPriority(id: String, priority: Int, now: Long) {}
        override suspend fun setRank(id: String, rank: Int, now: Long) {}
}

// ─── Factory helpers ──────────────────────────────────────────────────────────

private fun makeEngine(
    contact: TrustedContactEntity? = null,
    config: AutoAnswerConfigEntity = AutoAnswerConfigEntity(enabled = true)
): CallDecisionEngine {
    val contactRepo = TrustedContactRepository(FakeTrustedContactDao(contact))
    val configRepo  = AutoAnswerConfigRepository(FakeAutoAnswerConfigDao(config))
    return CallDecisionEngine(contactRepo, configRepo)
}

private fun trustedContact(
    number: String = "+15551234567",
    priority: Int = Priority.P1.score,
    enabled: Boolean = true,
    answerDelay: Int = 2
) = TrustedContactEntity(
    id                = "test-id",
    contactLookupKey  = "key",
    phoneNumber       = number,
    displayName       = "Test Person",
    priority          = priority,
    autoAnswerEnabled  = enabled,
    answerDelay       = answerDelay,
    createdAt         = 0L,
    updatedAt         = 0L
)

private fun activeConfig(
    sessionExpiry: Long? = null,
    scheduleEnabled: Boolean = false,
    scheduleStart: String? = null,
    scheduleEnd: String? = null,
    defaultDelay: Int = 2
) = AutoAnswerConfigEntity(
    enabled         = true,
    sessionExpiry   = sessionExpiry,
    defaultDelay    = defaultDelay,
    scheduleEnabled = scheduleEnabled,
    scheduleStart   = scheduleStart,
    scheduleEnd     = scheduleEnd
)

// ─── Tests ────────────────────────────────────────────────────────────────────

/**
 * Unit tests for [CallDecisionEngine] — covers all 7 PRD §31 rules and
 * direct mappings to PRD §44 test cases 01, 02, 03, 05, 10.
 *
 * PRD §45: ≥95% correct rule decisions across controlled testing.
 */
class CallDecisionEngineTest {

    // ── Rule 1: master switch ────────────────────────────────────────────────

    @Test fun `rule1 master switch OFF returns Normal`() = runTest {
        val engine = makeEngine(
            contact = trustedContact(),
            config  = AutoAnswerConfigEntity(enabled = false)
        )
        val result = engine.evaluate("+15551234567", hasActiveCall = false)
        assertTrue(result is DecisionResult.Normal)
        assertEquals("MANUALLY_HANDLED", (result as DecisionResult.Normal).reason)
    }

    // ── Rule 2: session expiry ───────────────────────────────────────────────

    @Test fun `rule2 expired session returns Normal`() = runTest {
        val configDao = FakeAutoAnswerConfigDao(activeConfig(
            sessionExpiry = System.currentTimeMillis() - 1_000L
        ))
        val engine = CallDecisionEngine(
            TrustedContactRepository(FakeTrustedContactDao(trustedContact())),
            AutoAnswerConfigRepository(configDao)
        )
        val result = engine.evaluate("+15551234567", hasActiveCall = false)
        assertTrue(result is DecisionResult.Normal)
        assertEquals("MANUALLY_HANDLED", (result as DecisionResult.Normal).reason)
        // Engine must proactively disable auto-answer
        assertFalse("Auto-answer must be disabled after expiry", configDao.getConfig().enabled)
    }

    @Test fun `rule2 valid future session returns AutoAnswer`() = runTest {
        val engine = makeEngine(
            contact = trustedContact(),
            config  = activeConfig(sessionExpiry = System.currentTimeMillis() + 3_600_000L)
        )
        assertTrue(engine.evaluate("+15551234567", false) is DecisionResult.AutoAnswer)
    }

    @Test fun `rule2 null sessionExpiry (permanent) is not blocked`() = runTest {
        val engine = makeEngine(trustedContact(), activeConfig(sessionExpiry = null))
        assertTrue(engine.evaluate("+15551234567", false) is DecisionResult.AutoAnswer)
    }

    // ── Rule 3: trusted contact lookup ───────────────────────────────────────

    @Test fun `rule3 unknown caller returns Normal`() = runTest {
        val engine = makeEngine(contact = null, config = activeConfig())
        val result = engine.evaluate("+15559999999", false)
        assertTrue(result is DecisionResult.Normal)
        assertEquals("MANUALLY_HANDLED", (result as DecisionResult.Normal).reason)
    }

    @Test fun `rule3 formatted number matches stored number`() = runTest {
        val engine = makeEngine(trustedContact(number = "+15551234567"), activeConfig())
        assertTrue("Formatted number should match via PhoneNumberUtils",
            engine.evaluate("5551234567", false) is DecisionResult.AutoAnswer)
    }

    // ── Rule 4: per-contact kill switch ──────────────────────────────────────

    @Test fun `rule4 contact disabled returns Normal`() = runTest {
        val engine = makeEngine(trustedContact(enabled = false), activeConfig())
        val result = engine.evaluate("+15551234567", false)
        assertTrue(result is DecisionResult.Normal)
        assertEquals("NOT_ANSWERED_CONTACT_DISABLED", (result as DecisionResult.Normal).reason)
    }

    // ── Rule 5: schedule window ───────────────────────────────────────────────

    @Test fun `rule5 schedule enabled within 00-00 to 23-59 returns AutoAnswer`() = runTest {
        val engine = makeEngine(
            trustedContact(),
            activeConfig(scheduleEnabled = true, scheduleStart = "00:00", scheduleEnd = "23:59")
        )
        assertTrue(engine.evaluate("+15551234567", false) is DecisionResult.AutoAnswer)
    }

    @Test fun `rule5 schedule disabled, narrow window is ignored`() = runTest {
        val engine = makeEngine(
            trustedContact(),
            activeConfig(scheduleEnabled = false, scheduleStart = "00:00", scheduleEnd = "00:01")
        )
        assertTrue("Disabled schedule must be ignored",
            engine.evaluate("+15551234567", false) is DecisionResult.AutoAnswer)
    }

    @Test fun `rule5 days of week evaluates correctly`() = runTest {
        val today = java.time.LocalDate.now().dayOfWeek.name
        
        // Allowed today
        val engine1 = makeEngine(
            trustedContact(),
            activeConfig(scheduleEnabled = true, scheduleStart = "00:00", scheduleEnd = "23:59")
                .copy(daysOfWeek = today)
        )
        assertTrue(engine1.evaluate("+15551234567", false) is DecisionResult.AutoAnswer)

        // Blocked today
        val blockedDay = if (today == "MONDAY") "TUESDAY" else "MONDAY"
        val engine2 = makeEngine(
            trustedContact(),
            activeConfig(scheduleEnabled = true, scheduleStart = "00:00", scheduleEnd = "23:59")
                .copy(daysOfWeek = blockedDay)
        )
        val result = engine2.evaluate("+15551234567", false)
        assertTrue(result is DecisionResult.Normal)
        assertEquals("NOT_ANSWERED_OUTSIDE_SCHEDULE", (result as DecisionResult.Normal).reason)
    }

    @Test fun `rule5 contact schedule is evaluated`() = runTest {
        val engine = makeEngine(
            trustedContact().copy(scheduleEnabled = true, scheduleStart = "00:00", scheduleEnd = "00:01"),
            activeConfig(scheduleEnabled = false)
        )
        val result = engine.evaluate("+15551234567", false)
        assertTrue(result is DecisionResult.Normal)
        assertEquals("NOT_ANSWERED_OUTSIDE_SCHEDULE", (result as DecisionResult.Normal).reason)
    }

    // ── Rule 6: competing call guard ─────────────────────────────────────────

    @Test fun `rule6 active call returns CompetingCall`() = runTest {
        val result = makeEngine(trustedContact(), activeConfig())
            .evaluate("+15551234567", hasActiveCall = true)
        assertTrue(result is DecisionResult.CompetingCall)
        assertEquals("NOT_ANSWERED_ACTIVE_CALL", (result as DecisionResult.CompetingCall).reason)
    }

    @Test fun `rule6 no active call returns AutoAnswer`() = runTest {
        assertTrue(makeEngine(trustedContact(), activeConfig())
            .evaluate("+15551234567", false) is DecisionResult.AutoAnswer)
    }

    // ── Rule 7: delay selection ───────────────────────────────────────────────

    @Test fun `rule7 uses contact delay when set`() = runTest {
        val result = makeEngine(trustedContact(answerDelay = 5), activeConfig())
            .evaluate("+15551234567", false) as DecisionResult.AutoAnswer
        assertEquals(5, result.delaySeconds)
    }

    @Test fun `rule7 falls back to defaultDelay when contact delay is 0`() = runTest {
        val result = makeEngine(
            trustedContact(answerDelay = 0),
            activeConfig(defaultDelay = 3)
        ).evaluate("+15551234567", false) as DecisionResult.AutoAnswer
        assertEquals("Should use defaultDelay when answerDelay==0", 3, result.delaySeconds)
    }

    // ── PRD §33 — determinism ─────────────────────────────────────────────────

    @Test fun `same inputs always return same result`() = runTest {
        repeat(10) {
            val result = makeEngine(trustedContact(), activeConfig())
                .evaluate("+15551234567", false)
            assertTrue("Run $it: expected AutoAnswer", result is DecisionResult.AutoAnswer)
        }
    }

    // ── PRD §44 Test 01 — P1 caller while idle ───────────────────────────────

    @Test fun `test01 P1 trusted caller idle returns AutoAnswer`() = runTest {
        val result = makeEngine(trustedContact(priority = Priority.P1.score), activeConfig())
            .evaluate("+15551234567", false)
        assertTrue(result is DecisionResult.AutoAnswer)
        assertEquals(Priority.P1.score, (result as DecisionResult.AutoAnswer).contact.priority)
    }

    // ── PRD §44 Test 02 — unknown caller ─────────────────────────────────────

    @Test fun `test02 unknown caller returns Normal`() = runTest {
        val result = makeEngine(null, activeConfig()).evaluate("+15550000000", false)
        assertTrue(result is DecisionResult.Normal)
    }

    // ── PRD §44 Test 03 — auto-answer OFF ────────────────────────────────────

    @Test fun `test03 auto-answer off returns Normal for trusted caller`() = runTest {
        val result = makeEngine(trustedContact(), AutoAnswerConfigEntity(enabled = false))
            .evaluate("+15551234567", false)
        assertTrue(result is DecisionResult.Normal)
    }

    // ── PRD §44 Test 05 — P3 active, P1 calls ────────────────────────────────

    @Test fun `test05 P1 caller while active call returns CompetingCall (never terminates)`() = runTest {
        val result = makeEngine(trustedContact(priority = Priority.P1.score), activeConfig())
            .evaluate("+15551234567", hasActiveCall = true)
        assertTrue("P1 call while active must return CompetingCall, not AutoAnswer",
            result is DecisionResult.CompetingCall)
    }

    // ── PRD §44 Test 10 — session expires ────────────────────────────────────

    @Test fun `test10 expired session disables auto-answer and returns Normal`() = runTest {
        val configDao = FakeAutoAnswerConfigDao(
            activeConfig(sessionExpiry = System.currentTimeMillis() - 60_000L)
        )
        val engine = CallDecisionEngine(
            TrustedContactRepository(FakeTrustedContactDao(trustedContact())),
            AutoAnswerConfigRepository(configDao)
        )
        val result = engine.evaluate("+15551234567", false)
        assertTrue("Expired session → Normal", result is DecisionResult.Normal)
        assertFalse("Engine must disable auto-answer", configDao.getConfig().enabled)
    }
}

package com.vimalchaudhary07.neurogenai.security

import org.junit.Assert.*
import org.junit.Test
import java.security.MessageDigest

class PinHasherTest {
    @Test fun saltsAreUniqueAndCorrectPinVerifies() {
        val first = PinHasher.hash("1234")
        val second = PinHasher.hash("1234")
        assertNotEquals(first, second)
        assertTrue(PinHasher.verify("1234", first))
        assertFalse(PinHasher.verify("4321", first))
    }
    @Test fun legacyHashesRemainValidForMigration() {
        val legacy = MessageDigest.getInstance("SHA-256").digest("1234".toByteArray())
            .joinToString("") { "%02x".format(it) }
        assertTrue(PinHasher.isLegacy(legacy))
        assertTrue(PinHasher.verify("1234", legacy))
        assertFalse(PinHasher.verify("4321", legacy))
    }
    @Test fun malformedHashesAndPinsFailClosed() {
        assertFalse(PinHasher.verify("1234", "pbkdf2-v1:not-valid:not-valid"))
        assertFalse(PinHasher.verify("abc", "invalid"))
    }
    @Test fun retryDelayIncreasesAndIsCapped() {
        assertEquals(0L, PinRetryPolicy.delayMillis(4))
        assertEquals(30_000L, PinRetryPolicy.delayMillis(5))
        assertEquals(60_000L, PinRetryPolicy.delayMillis(6))
        assertEquals(900_000L, PinRetryPolicy.delayMillis(100))
    }
}

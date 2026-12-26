package com.example.owner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnerValidationTest {
    @Test
    fun validFirestoreIdsAreAccepted() {
        assertTrue(isValidFirestoreId("user_abc-123"))
        assertTrue(isValidFirestoreId("UID987654321"))
        assertTrue(isValidFirestoreId("gift_0123456789abcdef"))
    }

    @Test
    fun unsafeOrEmptyFirestoreIdsAreRejected() {
        assertFalse(isValidFirestoreId(""))
        assertFalse(isValidFirestoreId("   "))
        assertFalse(isValidFirestoreId("users/other"))
        assertFalse(isValidFirestoreId("id with space"))
        assertFalse(isValidFirestoreId("a".repeat(129)))
    }

    @Test
    fun presetsStayWithinFirestoreLimits() {
        DEFAULT_GIFT_PRESETS.forEach { preset ->
            assertTrue(preset.coins in 0L..MAX_GIFT_COINS)
            assertTrue(preset.gems in 0L..MAX_GIFT_GEMS)
            assertTrue(preset.coins > 0L || preset.gems > 0L)
            assertTrue(preset.titleAr.length in 1..MAX_TITLE_LEN)
            assertTrue(preset.titleEn.length in 1..MAX_TITLE_LEN)
        }
        assertEquals("alzwahrysadq@gmail.com", OWNER_EMAIL)
    }
}

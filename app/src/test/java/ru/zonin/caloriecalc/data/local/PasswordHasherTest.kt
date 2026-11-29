package ru.zonin.caloriecalc.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * Модульные тесты хеширования паролей [PasswordHasher].
 */
class PasswordHasherTest {

    @Test
    fun `sha256 produces deterministic 64-char hex digest`() {
        val hash1 = PasswordHasher.sha256("User123")
        val hash2 = PasswordHasher.sha256("User123")
        val hashOther = PasswordHasher.sha256("Admin123")

        assertEquals(64, hash1.length)
        assertEquals(hash1, hash2)
        assertNotEquals(hash1, hashOther)
    }
}

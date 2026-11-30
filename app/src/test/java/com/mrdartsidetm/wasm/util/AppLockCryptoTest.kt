package com.mrdartsidetm.wasm.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockCryptoTest {

    @Test
    fun `4-digit App Lock PIN validation accepts 4 digits only`() {
        assertTrue(AppLockCrypto.isValidAppLockPin("1234"))
        assertTrue(AppLockCrypto.isValidAppLockPin("0000"))
        assertFalse(AppLockCrypto.isValidAppLockPin("123"))
        assertFalse(AppLockCrypto.isValidAppLockPin("12345"))
        assertFalse(AppLockCrypto.isValidAppLockPin("12a4"))
    }

    @Test
    fun `6-digit Chat Lock PIN rejects non-6-digit and 80085 prefix`() {
        assertTrue(AppLockCrypto.isValidChatLockPin("123456"))
        assertTrue(AppLockCrypto.isValidChatLockPin("098765"))
        assertFalse(AppLockCrypto.isValidChatLockPin("12345"))
        assertFalse(AppLockCrypto.isValidChatLockPin("80085"))
        assertFalse(AppLockCrypto.isValidChatLockPin("800850"))
        assertFalse(AppLockCrypto.isValidChatLockPin("800859"))
        assertFalse(AppLockCrypto.isValidChatLockPin("12345a"))
    }

    @Test
    fun `fail-safe code matches strictly 80085`() {
        assertTrue(AppLockCrypto.isChatLockFailSafeCode("80085"))
        assertFalse(AppLockCrypto.isChatLockFailSafeCode("80084"))
        assertFalse(AppLockCrypto.isChatLockFailSafeCode("800850"))
        assertFalse(AppLockCrypto.isChatLockFailSafeCode(""))
    }

    @Test
    fun `salted SHA-256 PIN hashing verifies matching PIN and rejects mismatches`() {
        val saltA = AppLockCrypto.generateSalt()
        val saltB = AppLockCrypto.generateSalt()
        assertNotEquals(saltA, saltB)

        val hash = AppLockCrypto.hashPin("482910", saltA)
        assertTrue(AppLockCrypto.verifyPin("482910", hash, saltA))
        assertFalse(AppLockCrypto.verifyPin("482911", hash, saltA))
        assertFalse(AppLockCrypto.verifyPin("482910", hash, saltB))
        assertFalse(AppLockCrypto.verifyPin("482910", null, saltA))
        assertFalse(AppLockCrypto.verifyPin("482910", hash, null))
    }
}

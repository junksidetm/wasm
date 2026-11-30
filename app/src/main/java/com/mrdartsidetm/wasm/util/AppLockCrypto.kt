package com.mrdartsidetm.wasm.util

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Cryptographic PIN hashing and validation utilities for App Lock (4-digit PIN)
 * and Chat Lock (6-digit numeric PIN with 5-digit `80085` fail-safe reset code).
 */
object AppLockCrypto {

    const val APP_LOCK_PIN_LENGTH = 4
    const val CHAT_LOCK_PIN_LENGTH = 6
    const val CHAT_LOCK_FAILSAFE_CODE = "80085"
    const val CHAT_LOCK_FAILSAFE_LENGTH = 5

    private val secureRandom = SecureRandom()

    fun isValidAppLockPin(pin: String): Boolean =
        pin.length == APP_LOCK_PIN_LENGTH && pin.all { it.isDigit() }

    /**
     * Chat Lock accepts strictly 6-digit numeric PINs. Rejects PINs starting with the 5-digit
     * fail-safe prefix (`80085`) so fail-safe entry never collides with a valid user PIN.
     */
    fun isValidChatLockPin(pin: String): Boolean =
        pin.length == CHAT_LOCK_PIN_LENGTH &&
            pin.all { it.isDigit() } &&
            !pin.startsWith(CHAT_LOCK_FAILSAFE_CODE)

    fun isChatLockFailSafeCode(input: String): Boolean =
        input == CHAT_LOCK_FAILSAFE_CODE

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(input: String, expectedHash: String?, salt: String?): Boolean {
        if (expectedHash.isNullOrBlank() || salt.isNullOrBlank()) return false
        val actualHash = hashPin(input, salt)
        return MessageDigest.isEqual(
            actualHash.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }
}

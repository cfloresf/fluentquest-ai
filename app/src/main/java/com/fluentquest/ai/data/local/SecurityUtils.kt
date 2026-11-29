package com.fluentquest.ai.data.local

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurityUtils {
    private const val ITERATIONS = 12000
    private const val KEY_LENGTH = 256

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hashPassword(password: String, salt: String): String {
        val spec = PBEKeySpec(
            password.toCharArray(),
            Base64.decode(salt, Base64.NO_WRAP),
            ITERATIONS,
            KEY_LENGTH
        )
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    fun verifyPassword(password: String, salt: String, expectedHash: String): Boolean {
        return hashPassword(password, salt) == expectedHash
    }

    fun calculateAppLevel(xp: Int): Int {
        // Progressive RPG-like curve: Level 1 = 0..199, Level 2 = 200..449, etc.
        var level = 1
        var threshold = 200
        var remaining = xp
        while (remaining >= threshold) {
            remaining -= threshold
            level++
            threshold = (threshold * 1.25).toInt()
        }
        return level
    }

    fun xpProgressInCurrentLevel(xp: Int): Pair<Int, Int> {
        var threshold = 200
        var remaining = xp
        while (remaining >= threshold) {
            remaining -= threshold
            threshold = (threshold * 1.25).toInt()
        }
        return remaining to threshold
    }
}

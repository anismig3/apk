package com.example.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object PasswordHasher {
    private const val ITERATIONS = 10_000

    fun hashSecret(plain: String, salt: String = generateSalt()): String {
        val digest = MessageDigest.getInstance("SHA-256")
        var bytes = "$salt:$plain".toByteArray(Charsets.UTF_8)
        repeat(ITERATIONS) {
            digest.reset()
            bytes = digest.digest(bytes)
        }
        val encoded = bytes.joinToString("") { "%02x".format(it) }
        return "$salt$$encoded"
    }

    fun verifySecret(plain: String, storedHash: String): Boolean {
        val parts = storedHash.split("$")
        if (parts.size != 2) return false
        val salt = parts[0]
        val expected = hashSecret(plain, salt)
        return constantTimeEquals(expected, storedHash)
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(12)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}

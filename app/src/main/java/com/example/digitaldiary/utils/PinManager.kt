package com.example.digitaldiary.utils

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinManager {

    private const val PREFS_NAME = "diary_security"
    private const val KEY_SALT = "pin_salt"
    private const val KEY_HASH = "pin_hash"

    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH = 256

    fun hasPin(context: Context): Boolean {
        val prefs = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        return prefs.contains(KEY_SALT) &&
                prefs.contains(KEY_HASH)
    }

    fun setPin(context: Context, pin: String) {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)

        val hash = hashPin(pin, salt)

        val prefs = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        prefs.edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
    }

    fun verifyPin(context: Context, enteredPin: String): Boolean {
        val prefs = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        val saltString = prefs.getString(KEY_SALT, null)
            ?: return false

        val hashString = prefs.getString(KEY_HASH, null)
            ?: return false

        val salt = Base64.decode(saltString, Base64.NO_WRAP)
        val storedHash = Base64.decode(hashString, Base64.NO_WRAP)

        val enteredHash = hashPin(enteredPin, salt)

        return MessageDigest.isEqual(storedHash, enteredHash)
    }

    private fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(
            pin.toCharArray(),
            salt,
            ITERATIONS,
            KEY_LENGTH
        )

        return try {
            SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }
}
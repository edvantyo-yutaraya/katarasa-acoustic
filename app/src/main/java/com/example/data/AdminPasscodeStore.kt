package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.security.MessageDigest

private val Context.katarasaPrefs: DataStore<Preferences> by preferencesDataStore(name = "katarasa_admin_prefs")

class AdminPasscodeStore(private val context: Context) {

    private val passcodeHashKey = stringPreferencesKey("admin_passcode_hash")
    private val lastGuestNameKey = stringPreferencesKey("last_guest_name")

    suspend fun verifyPasscode(rawInput: String): Boolean {
        val normalized = normalizeCode(rawInput)
        if (normalized.isEmpty()) return false
        val prefs = context.katarasaPrefs.data.first()
        val storedHash = prefs[passcodeHashKey] ?: sha256(DEFAULT_PASSCODE)
        return sha256(normalized) == storedHash
    }

    suspend fun updatePasscode(currentInput: String, newInput: String): Result<Unit> {
        if (!verifyPasscode(currentInput)) {
            return Result.failure(IllegalArgumentException("Kata kunci saat ini tidak cocok."))
        }
        val cleanNew = normalizeCode(newInput)
        if (cleanNew.length < 4) {
            return Result.failure(IllegalArgumentException("Kata kunci baru minimal 4 karakter."))
        }
        context.katarasaPrefs.edit { prefs ->
            prefs[passcodeHashKey] = sha256(cleanNew)
        }
        return Result.success(Unit)
    }

    suspend fun getLastGuestName(): String {
        val prefs = context.katarasaPrefs.data.first()
        return prefs[lastGuestNameKey].orEmpty()
    }

    suspend fun saveLastGuestName(name: String) {
        val clean = name.trim()
        if (clean.isNotEmpty()) {
            context.katarasaPrefs.edit { prefs ->
                prefs[lastGuestNameKey] = clean.take(50)
            }
        }
    }

    private fun normalizeCode(code: String): String = code.trim().uppercase()

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val DEFAULT_PASSCODE = "KATARASA"
    }
}

package com.goalpet.finance.data

import android.content.Context
import com.goalpet.finance.domain.AppCurrency
import com.goalpet.finance.ui.i18n.AppLanguage
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

enum class AppThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.find { it.code == code } ?: SYSTEM
    }
}

enum class AppVisualStyle(val code: String) {
    CALM_SAGE("calm_sage"),
    OBSIDIAN_LUXURY("obsidian_luxury"),
    WARM_BENTO("warm_bento");

    companion object {
        fun fromCode(code: String?): AppVisualStyle =
            entries.find { it.code == code } ?: CALM_SAGE
    }
}

class AppPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLanguage(): AppLanguage =
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.VI.code))

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
    }

    fun getCurrency(): AppCurrency =
        AppCurrency.fromCode(prefs.getString(KEY_CURRENCY, AppCurrency.VND.code))

    fun setCurrency(currency: AppCurrency) {
        prefs.edit().putString(KEY_CURRENCY, currency.code).apply()
    }

    fun getThemeMode(): AppThemeMode =
        AppThemeMode.fromCode(prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.code))

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.code).apply()
    }

    fun getVisualStyle(): AppVisualStyle =
        AppVisualStyle.fromCode(prefs.getString(KEY_VISUAL_STYLE, AppVisualStyle.CALM_SAGE.code))

    fun setVisualStyle(style: AppVisualStyle) {
        prefs.edit().putString(KEY_VISUAL_STYLE, style.code).apply()
    }

    fun isOnboardingDone(): Boolean = prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    fun setOnboardingDone(done: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply()
    }

    fun isPinEnabled(): Boolean = !prefs.getString(KEY_PIN_HASH, null).isNullOrEmpty()

    fun savePin(pin: String) {
        val salt = generateSalt()
        val hash = hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash)
            .putInt(KEY_FAILED_PIN_ATTEMPTS, 0)
            .putLong(KEY_PIN_LOCKOUT_UNTIL, 0L)
            .apply()
    }

    fun savePinWithRecovery(pin: String): String {
        val pinSalt = generateSalt()
        val pinHash = hashPin(pin, pinSalt)
        val recoveryCode = generateRecoveryCode()
        val recoverySalt = generateSalt()
        val recoveryHash = hashPin(normalizeRecoveryCode(recoveryCode), recoverySalt)
        prefs.edit()
            .putString(KEY_PIN_SALT, pinSalt)
            .putString(KEY_PIN_HASH, pinHash)
            .putString(KEY_RECOVERY_SALT, recoverySalt)
            .putString(KEY_RECOVERY_HASH, recoveryHash)
            .putInt(KEY_FAILED_PIN_ATTEMPTS, 0)
            .putLong(KEY_PIN_LOCKOUT_UNTIL, 0L)
            .apply()
        return recoveryCode
    }

    fun hasRecoveryCode(): Boolean = !prefs.getString(KEY_RECOVERY_HASH, null).isNullOrEmpty()

    fun verifyRecoveryCode(rawCode: String): Boolean {
        val normalized = normalizeRecoveryCode(rawCode)
        if (normalized.isEmpty()) return false
        val salt = prefs.getString(KEY_RECOVERY_SALT, null) ?: return false
        val savedHash = prefs.getString(KEY_RECOVERY_HASH, null) ?: return false
        val candidateHash = hashPin(normalized, salt)
        return MessageDigest.isEqual(
            candidateHash.toByteArray(Charsets.UTF_8),
            savedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun regenerateRecoveryCode(): String {
        val recoveryCode = generateRecoveryCode()
        val recoverySalt = generateSalt()
        val recoveryHash = hashPin(normalizeRecoveryCode(recoveryCode), recoverySalt)
        prefs.edit()
            .putString(KEY_RECOVERY_SALT, recoverySalt)
            .putString(KEY_RECOVERY_HASH, recoveryHash)
            .apply()
        return recoveryCode
    }

    fun verifyPin(pin: String): Boolean {
        val salt = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val savedHash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val candidateHash = hashPin(pin, salt)
        return MessageDigest.isEqual(
            candidateHash.toByteArray(Charsets.UTF_8),
            savedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .remove(KEY_RECOVERY_SALT)
            .remove(KEY_RECOVERY_HASH)
            .putInt(KEY_FAILED_PIN_ATTEMPTS, 0)
            .putLong(KEY_PIN_LOCKOUT_UNTIL, 0L)
            .putBoolean(KEY_BIOMETRIC_ENABLED, false)
            .apply()
    }

    fun recordFailedPinAttempt(nowMillis: Long = System.currentTimeMillis()): Long {
        val nextAttempts = prefs.getInt(KEY_FAILED_PIN_ATTEMPTS, 0) + 1
        return if (nextAttempts >= MAX_FAILED_PIN_ATTEMPTS) {
            val lockoutUntil = nowMillis + PIN_LOCKOUT_DURATION_MS
            prefs.edit()
                .putInt(KEY_FAILED_PIN_ATTEMPTS, 0)
                .putLong(KEY_PIN_LOCKOUT_UNTIL, lockoutUntil)
                .apply()
            lockoutUntil
        } else {
            prefs.edit()
                .putInt(KEY_FAILED_PIN_ATTEMPTS, nextAttempts)
                .apply()
            0L
        }
    }

    fun resetFailedPinAttempts() {
        prefs.edit()
            .putInt(KEY_FAILED_PIN_ATTEMPTS, 0)
            .putLong(KEY_PIN_LOCKOUT_UNTIL, 0L)
            .apply()
    }

    fun getLockoutRemainingSeconds(nowMillis: Long = System.currentTimeMillis()): Int {
        val lockoutUntil = prefs.getLong(KEY_PIN_LOCKOUT_UNTIL, 0L)
        val remainingMs = lockoutUntil - nowMillis
        if (remainingMs <= 0L) return 0
        return ((remainingMs + 999L) / 1000L).toInt()
    }

    fun isBiometricEnabled(): Boolean =
        isPinEnabled() && prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled && isPinEnabled()).apply()
    }

    companion object {
        private const val PREFS_NAME = "goalpet_prefs"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_CURRENCY = "app_currency"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_VISUAL_STYLE = "app_visual_style"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_RECOVERY_SALT = "recovery_salt"
        private const val KEY_RECOVERY_HASH = "recovery_hash"
        private const val KEY_FAILED_PIN_ATTEMPTS = "failed_pin_attempts"
        private const val KEY_PIN_LOCKOUT_UNTIL = "pin_lockout_until"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"

        const val MAX_FAILED_PIN_ATTEMPTS = 5
        const val PIN_LOCKOUT_DURATION_MS = 30_000L

        // Base32 alphabet excluding ambiguous 0, O, 1, I
        private const val RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private const val RECOVERY_CODE_RAW_LENGTH = 12

        fun generateRecoveryCode(): String {
            val random = SecureRandom()
            val chars = CharArray(RECOVERY_CODE_RAW_LENGTH) {
                RECOVERY_ALPHABET[random.nextInt(RECOVERY_ALPHABET.length)]
            }
            val raw = String(chars)
            return "${raw.substring(0, 4)}-${raw.substring(4, 8)}-${raw.substring(8, 12)}"
        }

        fun normalizeRecoveryCode(raw: String): String =
            raw.replace("-", "")
                .replace(Regex("\\s+"), "")
                .uppercase(Locale.ROOT)

        fun hashPin(pin: String, salt: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
            return bytes.toHex()
        }

        private fun generateSalt(): String =
            ByteArray(16).apply { SecureRandom().nextBytes(this) }.toHex()

        private fun ByteArray.toHex(): String =
            joinToString("") { "%02x".format(it) }
    }
}

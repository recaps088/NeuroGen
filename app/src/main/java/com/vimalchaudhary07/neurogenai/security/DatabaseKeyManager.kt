package com.vimalchaudhary07.neurogenai.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DatabaseKeyManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun getOrCreateDatabaseKey(): ByteArray {
        val existing = preferences.getString(KEY_ENCRYPTED_DATABASE_KEY, null)
        if (existing != null) {
            return decrypt(existing).also {
                check(it.size == SQLCIPHER_KEY_BYTES) { "Invalid database key length." }
            }
        }
        val dbFile = context.getDatabasePath("neurogenai.db")
        check(listOf("", "-wal", "-shm", "-journal").none { suffix ->
            java.io.File(dbFile.path + suffix).exists()
        }) { "Database exists but its encryption key is missing." }
        return ByteArray(SQLCIPHER_KEY_BYTES).also { passphrase ->
            SecureRandom().nextBytes(passphrase)
            check(preferences.edit()
                .putString(KEY_ENCRYPTED_DATABASE_KEY, encrypt(passphrase))
                .commit()) { "Unable to persist database key." }
        }
    }

    /** Called only after an explicitly authorized and successful database deletion. */
    @Synchronized
    fun clearAfterDatabaseDeleted() {
        val dbFile = context.getDatabasePath("neurogenai.db")
        check(listOf("", "-wal", "-shm", "-journal").none { suffix ->
            java.io.File(dbFile.path + suffix).exists()
        }) { "Refusing to clear the encryption key while database files exist." }
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS)
        check(preferences.edit().remove(KEY_ENCRYPTED_DATABASE_KEY).commit()) {
            "Unable to remove the stored database key."
        }
    }

    private fun encrypt(plainBytes: ByteArray): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateWrappingKey())
        val cipherText = cipher.doFinal(plainBytes)
        return listOf(cipher.iv, cipherText)
            .joinToString(separator = ":") { Base64.encodeToString(it, Base64.NO_WRAP) }
    }

    private fun decrypt(encodedPayload: String): ByteArray {
        val parts = encodedPayload.split(":")
        require(parts.size == 2) { "Invalid encrypted database key payload." }
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val cipherText = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val wrappingKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            ?: error("Database wrapping key is unavailable.")
        cipher.init(Cipher.DECRYPT_MODE, wrappingKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(cipherText)
    }

    private fun getOrCreateWrappingKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) {
            return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
                ?: error("Database wrapping key is unavailable.")
        }

        Log.d("KEY_DEBUG", "KEY_DEBUG: Generating new wrapping key in AndroidKeyStore...")
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(WRAPPING_KEY_BITS)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val GCM_TAG_BITS = 128
        const val KEY_ALIAS = "neurogenai_db_key"
        const val KEY_ENCRYPTED_DATABASE_KEY = "encrypted_database_key"
        const val PREFS_NAME = "neurogen_secure_storage"
        const val SQLCIPHER_KEY_BYTES = 32
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val WRAPPING_KEY_BITS = 256
    }
}

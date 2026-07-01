package com.ezsearch.browser.engine

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PasswordEncryptionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences("ezsearch_password_vault", Context.MODE_PRIVATE)
    private val KEYSTORE_ALIAS = "ezsearch_master_key"
    private val ANDROID_KEYSTORE = "AndroidKeyStore"

    private fun getOrCreateSecretKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
            keyStore.load(null)
            if (keyStore.containsAlias(KEYSTORE_ALIAS)) {
                (keyStore.getEntry(KEYSTORE_ALIAS, null) as KeyStore.SecretKeyEntry).secretKey
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val keyGenerator = KeyGenerator.getInstance(
                        KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE
                    )
                    keyGenerator.init(
                        KeyGenParameterSpec.Builder(
                            KEYSTORE_ALIAS,
                            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                        )
                            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                            .build()
                    )
                    keyGenerator.generateKey()
                } else null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun encrypt(plainText: String): String {
        return try {
            val secretKey = getOrCreateSecretKey() ?: return plainText
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = iv + encrypted
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            e.printStackTrace()
            plainText
        }
    }

    fun decrypt(encryptedText: String): String {
        return try {
            val secretKey = getOrCreateSecretKey() ?: return encryptedText
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val combined = Base64.decode(encryptedText, Base64.NO_WRAP)
            val iv = combined.copyOfRange(0, 12)
            val encrypted = combined.copyOfRange(12, combined.size)
            val spec = GCMParameterSpec(128, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (e: Exception) {
            e.printStackTrace()
            encryptedText
        }
    }

    fun isMasterPasswordSet(): Boolean {
        return prefs.contains("master_password_hash")
    }

    fun setMasterPassword(password: String) {
        val hash = java.security.MessageDigest.getInstance("SHA-256").digest(password.toByteArray(Charsets.UTF_8))
        val hashStr = Base64.encodeToString(hash, Base64.NO_WRAP)
        prefs.edit().putString("master_password_hash", hashStr).apply()
    }

    fun verifyMasterPassword(password: String): Boolean {
        val stored = prefs.getString("master_password_hash", "") ?: return false
        val hash = java.security.MessageDigest.getInstance("SHA-256").digest(password.toByteArray(Charsets.UTF_8))
        val hashStr = Base64.encodeToString(hash, Base64.NO_WRAP)
        return stored == hashStr
    }

    fun generatePassword(length: Int = 16): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#\$%^&*()_+-=[]{}|;:,.<>?"
        val result = chars.toMutableList()
        val random = java.security.SecureRandom()
        // Ensure at least one of each type
        val sb = StringBuilder()
        sb.append(chars[random.nextInt(26)])
        sb.append(chars[26 + random.nextInt(26)])
        sb.append(chars[52 + random.nextInt(10)])
        sb.append(chars[62 + random.nextInt(chars.length - 62)])
        for (i in 4 until length) {
            sb.append(chars[random.nextInt(chars.length)])
        }
        // Shuffle using MutableList
        val list = sb.toString().toMutableList()
        list.shuffle(random)
        return list.joinToString("")
    }
}

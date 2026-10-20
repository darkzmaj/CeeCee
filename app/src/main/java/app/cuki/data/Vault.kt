package app.cuki.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import app.cuki.core.Native
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypted on-device storage.
 *
 * A random 256-bit data key encrypts the vault in the Rust core (AES-256-GCM via HKDF subkey).
 * That data key is itself wrapped by a non-exportable AES key living in the Android Keystore
 * (StrongBox / TEE when available), so the raw key never touches disk.
 */
class Vault(private val ctx: Context) {
    private val dir = File(ctx.noBackupFilesDir, "vault").apply { mkdirs() }
    private val dataFile = AtomicFile(File(dir, "cuki.vault"))
    private val keyFile = AtomicFile(File(dir, "cuki.key"))
    private val aad = "cuki/vault/v1".toByteArray()

    @Volatile private var dataKey: ByteArray? = null

    private fun keystoreKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        fun gen(strongBox: Boolean): SecretKey {
            val g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .apply { if (strongBox && android.os.Build.VERSION.SDK_INT >= 28) setIsStrongBoxBacked(true) }
                .build()
            g.init(spec)
            return g.generateKey()
        }
        return runCatching { gen(true) }.getOrElse { gen(false) }
    }

    private fun key(): ByteArray {
        dataKey?.let { return it }
        synchronized(this) {
            dataKey?.let { return it }
            val k = if (keyFile.baseFile.exists()) {
                val blob = keyFile.readFully()
                val iv = blob.copyOfRange(0, 12)
                val c = Cipher.getInstance("AES/GCM/NoPadding")
                c.init(Cipher.DECRYPT_MODE, keystoreKey(), GCMParameterSpec(128, iv))
                c.doFinal(blob, 12, blob.size - 12)
            } else {
                val fresh = Native.randomBytes(32)
                val c = Cipher.getInstance("AES/GCM/NoPadding")
                c.init(Cipher.ENCRYPT_MODE, keystoreKey())
                val wrapped = c.iv + c.doFinal(fresh)
                write(keyFile, wrapped)
                fresh
            }
            dataKey = k
            return k
        }
    }

    fun load(): String? {
        if (!dataFile.baseFile.exists()) return null
        val blob = dataFile.readFully()
        val pt = Native.open(key(), blob, aad) ?: return null
        return String(pt, Charsets.UTF_8).also { pt.fill(0) }
    }

    fun save(json: String) {
        val pt = json.toByteArray(Charsets.UTF_8)
        val blob = Native.seal(key(), pt, aad) ?: error("encryption failed")
        pt.fill(0)
        write(dataFile, blob)
    }

    /** Irreversibly destroys all data and keys. */
    fun wipe() {
        dataFile.delete(); keyFile.delete()
        dataKey?.fill(0); dataKey = null
        runCatching { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(ALIAS) }
    }

    private fun write(f: AtomicFile, bytes: ByteArray) {
        val s = f.startWrite()
        try { s.write(bytes); f.finishWrite(s) } catch (e: Throwable) { f.failWrite(s); throw e }
    }

    companion object { private const val ALIAS = "cuki.vault.master" }
}

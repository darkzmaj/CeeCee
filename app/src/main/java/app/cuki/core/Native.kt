package app.cuki.core

/** JNI bridge to the Rust core (rust/cuki_core). */
object Native {
    init { System.loadLibrary("cuki_core") }

    external fun version(): String
    external fun randomBytes(n: Int): ByteArray
    /** AES-256-GCM (HKDF-derived subkey). Returns null on failure. */
    external fun seal(key: ByteArray, plaintext: ByteArray, aad: ByteArray): ByteArray?
    /** Returns null if the blob was tampered with or the key is wrong. */
    external fun open(key: ByteArray, blob: ByteArray, aad: ByteArray): ByteArray?
}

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
    external fun totpNow(secret: ByteArray, unixSeconds: Long): Int
    /** Returns the matched time-step, or -1. */
    external fun totpVerify(secret: ByteArray, code: String, unixSeconds: Long, window: Int): Long
    external fun base32(data: ByteArray): String
    /** Row-major QR modules; width = sqrt(size). */
    external fun qr(text: String): BooleanArray?
}

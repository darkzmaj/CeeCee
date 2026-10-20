use aes_gcm::aead::{Aead, KeyInit, Payload};
use aes_gcm::{Aes256Gcm, Nonce};
use hkdf::Hkdf;
use sha2::Sha256;
use zeroize::Zeroize;

pub const NONCE_LEN: usize = 12;
const MAGIC: &[u8; 4] = b"CUK1";

pub fn random_bytes(n: usize) -> Vec<u8> {
    let mut v = vec![0u8; n];
    getrandom::getrandom(&mut v).expect("os rng unavailable");
    v
}

/// Derives a per-purpose subkey so the master key is never used directly.
fn subkey(master: &[u8], info: &[u8]) -> [u8; 32] {
    let hk = Hkdf::<Sha256>::new(Some(b"cuki.vault.v1"), master);
    let mut out = [0u8; 32];
    hk.expand(info, &mut out).expect("hkdf length");
    out
}

/// Output layout: MAGIC(4) | nonce(12) | ciphertext+tag
pub fn seal(master: &[u8], plaintext: &[u8], aad: &[u8]) -> Option<Vec<u8>> {
    if master.len() != 32 {
        return None;
    }
    let mut k = subkey(master, b"aead");
    let cipher = Aes256Gcm::new_from_slice(&k).ok()?;
    k.zeroize();
    let nonce = random_bytes(NONCE_LEN);
    let ct = cipher
        .encrypt(Nonce::from_slice(&nonce), Payload { msg: plaintext, aad })
        .ok()?;
    let mut out = Vec::with_capacity(4 + NONCE_LEN + ct.len());
    out.extend_from_slice(MAGIC);
    out.extend_from_slice(&nonce);
    out.extend_from_slice(&ct);
    Some(out)
}

pub fn open(master: &[u8], blob: &[u8], aad: &[u8]) -> Option<Vec<u8>> {
    if master.len() != 32 || blob.len() < 4 + NONCE_LEN + 16 || &blob[..4] != MAGIC {
        return None;
    }
    let mut k = subkey(master, b"aead");
    let cipher = Aes256Gcm::new_from_slice(&k).ok()?;
    k.zeroize();
    let nonce = &blob[4..4 + NONCE_LEN];
    cipher
        .decrypt(Nonce::from_slice(nonce), Payload { msg: &blob[4 + NONCE_LEN..], aad })
        .ok()
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn roundtrip_and_tamper() {
        let key = random_bytes(32);
        let blob = seal(&key, b"hello cuki", b"ad").unwrap();
        assert_eq!(open(&key, &blob, b"ad").unwrap(), b"hello cuki");
        assert!(open(&key, &blob, b"other").is_none());
        let mut bad = blob.clone();
        let last = bad.len() - 1;
        bad[last] ^= 1;
        assert!(open(&key, &bad, b"ad").is_none());
    }
}

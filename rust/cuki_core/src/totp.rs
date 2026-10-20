use hmac::{Hmac, Mac};
use sha1::Sha1;
use subtle::ConstantTimeEq;

type HmacSha1 = Hmac<Sha1>;

pub fn hotp(secret: &[u8], counter: u64, digits: u32) -> u32 {
    let mut mac = HmacSha1::new_from_slice(secret).expect("any key length");
    mac.update(&counter.to_be_bytes());
    let h = mac.finalize().into_bytes();
    let off = (h[19] & 0x0f) as usize;
    let bin = ((h[off] as u32 & 0x7f) << 24)
        | ((h[off + 1] as u32) << 16)
        | ((h[off + 2] as u32) << 8)
        | (h[off + 3] as u32);
    bin % 10u32.pow(digits)
}

pub fn totp(secret: &[u8], unix: u64, period: u64, digits: u32) -> u32 {
    hotp(secret, unix / period, digits)
}

/// Returns the matched time step (for replay protection) or -1.
/// Checks every candidate in constant time so timing leaks nothing.
pub fn verify(secret: &[u8], code: &str, unix: u64, window: i64) -> i64 {
    let code = code.trim();
    if code.len() != 6 || !code.bytes().all(|b| b.is_ascii_digit()) {
        return -1;
    }
    let step = (unix / 30) as i64;
    let mut found: i64 = -1;
    for d in -window..=window {
        let s = step + d;
        if s < 0 {
            continue;
        }
        let cand = format!("{:06}", hotp(secret, s as u64, 6));
        if bool::from(cand.as_bytes().ct_eq(code.as_bytes())) {
            found = s;
        }
    }
    found
}

const B32: &[u8; 32] = b"ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

pub fn base32(data: &[u8]) -> String {
    let mut out = String::new();
    let (mut buf, mut bits) = (0u32, 0u32);
    for &b in data {
        buf = (buf << 8) | b as u32;
        bits += 8;
        while bits >= 5 {
            out.push(B32[((buf >> (bits - 5)) & 31) as usize] as char);
            bits -= 5;
        }
    }
    if bits > 0 {
        out.push(B32[((buf << (5 - bits)) & 31) as usize] as char);
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn rfc6238_vectors() {
        let s = b"12345678901234567890";
        assert_eq!(totp(s, 59, 30, 8), 94287082);
        assert_eq!(totp(s, 1111111109, 30, 8), 7081804);
        assert_eq!(totp(s, 2000000000, 30, 8), 69279037);
    }
    #[test]
    fn verify_window() {
        let s = b"12345678901234567890";
        let c = format!("{:06}", totp(s, 1_000_000, 30, 6));
        assert!(verify(s, &c, 1_000_000 + 30, 1) >= 0);
        assert_eq!(verify(s, &c, 1_000_000 + 120, 1), -1);
    }
    #[test]
    fn b32() {
        assert_eq!(base32(b"foobar"), "MZXW6YTBOI");
    }
}

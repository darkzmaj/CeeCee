//! Cuki native core.
//!
//! Everything security-sensitive lives here: authenticated encryption of the
//! on-device vault (AES-256-GCM), RFC 6238 TOTP for Google Authenticator,
//! CSPRNG access, Base32 and QR matrix generation for the enrolment code.

pub mod crypto;
pub mod totp;
pub mod qr;
mod jni_api;

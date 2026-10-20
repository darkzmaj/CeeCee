use jni::objects::{JByteArray, JClass, JString};
use jni::sys::{jboolean, jbooleanArray, jbyteArray, jint, jlong, jstring};
use jni::JNIEnv;
use zeroize::Zeroize;

use crate::{crypto, qr, totp};

fn bytes(env: &JNIEnv, a: &JByteArray) -> Vec<u8> {
    if a.is_null() {
        return Vec::new();
    }
    env.convert_byte_array(a).unwrap_or_default()
}

fn out(env: &JNIEnv, v: Option<Vec<u8>>) -> jbyteArray {
    match v {
        Some(v) => env
            .byte_array_from_slice(&v)
            .map(|a| a.into_raw())
            .unwrap_or(std::ptr::null_mut()),
        None => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_app_cuki_core_Native_version<'l>(env: JNIEnv<'l>, _c: JClass<'l>) -> jstring {
    env.new_string(concat!("cuki_core ", env!("CARGO_PKG_VERSION"), " (rust)"))
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_app_cuki_core_Native_randomBytes<'l>(env: JNIEnv<'l>, _c: JClass<'l>, n: jint) -> jbyteArray {
    out(&env, Some(crypto::random_bytes(n.max(0) as usize)))
}

#[no_mangle]
pub extern "system" fn Java_app_cuki_core_Native_seal<'l>(
    env: JNIEnv<'l>, _c: JClass<'l>, key: JByteArray<'l>, pt: JByteArray<'l>, aad: JByteArray<'l>,
) -> jbyteArray {
    let mut k = bytes(&env, &key);
    let mut p = bytes(&env, &pt);
    let a = bytes(&env, &aad);
    let r = crypto::seal(&k, &p, &a);
    k.zeroize();
    p.zeroize();
    out(&env, r)
}

#[no_mangle]
pub extern "system" fn Java_app_cuki_core_Native_open<'l>(
    env: JNIEnv<'l>, _c: JClass<'l>, key: JByteArray<'l>, blob: JByteArray<'l>, aad: JByteArray<'l>,
) -> jbyteArray {
    let mut k = bytes(&env, &key);
    let b = bytes(&env, &blob);
    let a = bytes(&env, &aad);
    let mut r = crypto::open(&k, &b, &a);
    k.zeroize();
    let res = out(&env, r.clone());
    if let Some(v) = r.as_mut() {
        v.zeroize();
    }
    res
}

#[no_mangle]
pub extern "system" fn Java_app_cuki_core_Native_totpNow<'l>(
    env: JNIEnv<'l>, _c: JClass<'l>, secret: JByteArray<'l>, unix: jlong,
) -> jint {
    let mut s = bytes(&env, &secret);
    let r = totp::totp(&s, unix.max(0) as u64, 30, 6) as jint;
    s.zeroize();
    r
}

#[no_mangle]
pub extern "system" fn Java_app_cuki_core_Native_totpVerify<'l>(
    mut env: JNIEnv<'l>, _c: JClass<'l>, secret: JByteArray<'l>, code: JString<'l>, unix: jlong, window: jint,
) -> jlong {
    let mut s = bytes(&env, &secret);
    let c: String = env.get_string(&code).map(|s| s.into()).unwrap_or_default();
    let r = totp::verify(&s, &c, unix.max(0) as u64, window as i64);
    s.zeroize();
    r
}

#[no_mangle]
pub extern "system" fn Java_app_cuki_core_Native_base32<'l>(env: JNIEnv<'l>, _c: JClass<'l>, data: JByteArray<'l>) -> jstring {
    let d = bytes(&env, &data);
    env.new_string(totp::base32(&d)).map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut())
}

/// Returns width*width booleans (row-major); width = sqrt(len).
#[no_mangle]
pub extern "system" fn Java_app_cuki_core_Native_qr<'l>(mut env: JNIEnv<'l>, _c: JClass<'l>, text: JString<'l>) -> jbooleanArray {
    let t: String = env.get_string(&text).map(|s| s.into()).unwrap_or_default();
    let Some((_, m)) = qr::matrix(&t) else { return std::ptr::null_mut() };
    let v: Vec<jboolean> = m.into_iter().map(|b| b as jboolean).collect();
    match env.new_boolean_array(v.len() as i32) {
        Ok(arr) => {
            let _ = env.set_boolean_array_region(&arr, 0, &v);
            arr.into_raw()
        }
        Err(_) => std::ptr::null_mut(),
    }
}

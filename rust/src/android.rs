//! JNI entry points for org.telegram.margelet.MargeletRust.
use jni::{
    objects::{JClass, JString},
    sys::{jint, jstring},
    JNIEnv,
};
use std::ptr::null_mut;

#[no_mangle]
pub extern "system" fn Java_org_telegram_margelet_MargeletRust_maskNative(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    value: JString<'_>,
) -> jstring {
    let Ok(value) = env.get_string(&value) else { return null_mut() };
    let value: String = value.into();
    env.new_string(crate::mask_if(&value, true))
        .map_or(null_mut(), JString::into_raw)
}

#[no_mangle]
pub extern "system" fn Java_org_telegram_margelet_MargeletRust_pluginNameNative(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    filename: JString<'_>,
) -> jstring {
    let Ok(filename) = env.get_string(&filename) else { return null_mut() };
    let filename: String = filename.into();
    crate::plugin_name(&filename)
        .and_then(|name| env.new_string(name).ok())
        .map_or(null_mut(), JString::into_raw)
}

#[no_mangle]
pub extern "system" fn Java_org_telegram_margelet_MargeletRust_lineLimitNative(
    _env: JNIEnv<'_>,
    _class: JClass<'_>,
    lines: jint,
) -> jint {
    crate::ComposerSettings { max_lines: lines, ..Default::default() }
        .line_limit()
        .unwrap_or(jint::MAX)
}

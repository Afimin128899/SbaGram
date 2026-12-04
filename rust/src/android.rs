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

#[no_mangle]
pub extern "system" fn Java_org_telegram_margelet_MargeletRust_startLoginNative(
    _env: JNIEnv<'_>,
    _class: JClass<'_>,
    previous: jint,
) -> jint {
    crate::login::start(previous as u32) as jint
}

#[no_mangle]
pub extern "system" fn Java_org_telegram_margelet_MargeletRust_finishLoginNative(
    _env: JNIEnv<'_>,
    _class: JClass<'_>,
    state: jint,
    attempt: jint,
) -> jint {
    crate::login::finish(state as u32, attempt as u32).map_or(state, |finished| finished as jint)
}

#[no_mangle]
pub extern "system" fn Java_org_telegram_margelet_MargeletRust_loginTimeoutNative(
    _env: JNIEnv<'_>,
    _class: JClass<'_>,
) -> jint {
    crate::login::CODE_REQUEST_TIMEOUT_MS as jint
}

#[no_mangle]
pub extern "system" fn Java_org_telegram_margelet_MargeletRust_routeNative(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    url: JString<'_>,
) -> jni::sys::jobjectArray {
    let Ok(url) = env.get_string(&url) else { return null_mut() };
    let url: String = url.into();
    let Some(destination) = crate::deep_link::parse(&url) else { return null_mut() };

    use crate::deep_link::Destination::*;
    let parts = match &destination {
        Settings => ["settings", "", ""],
        Donate => ["donate", "", ""],
        Plugins => ["plugins", "", ""],
        PluginStore => ["store", "", ""],
        Markup => ["markup", "", ""],
        Sound => ["sound", "", ""],
        Streamer => ["streamer", "", ""],
        Profile => ["profile", "", ""],
        Badges => ["badges", "", ""],
        Fonts => ["fonts", "", ""],
        Updates => ["updates", "", ""],
        Wall(argument) => ["wall", argument, ""],
        External(target) => ["", "", target],
        Unknown(name) => [name.as_str(), "", ""],
    };
    let Ok(array) = env.new_object_array(3, "java/lang/String", jni::objects::JObject::null())
        else { return null_mut() };
    for (index, part) in parts.into_iter().enumerate() {
        let Ok(part) = env.new_string(part) else { return null_mut() };
        if env.set_object_array_element(&array, index as jint, part).is_err() {
            return null_mut();
        }
    }
    array.into_raw()
}

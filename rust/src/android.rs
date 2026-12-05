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

#[no_mangle]
pub extern "system" fn Java_org_telegram_margelet_MargeletRust_clipboardNative(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    text: JString<'_>,
    spans: jni::objects::JIntArray<'_>,
    links: jni::objects::JObjectArray<'_>,
    enabled: jint,
) -> jni::sys::jobjectArray {
    clipboard(&mut env, text, spans, links, enabled)
        .map_or(null_mut(), jni::objects::JObjectArray::into_raw)
}

fn clipboard<'local>(
    env: &mut JNIEnv<'local>,
    text: JString<'_>,
    spans: jni::objects::JIntArray<'_>,
    links: jni::objects::JObjectArray<'_>,
    enabled: jint,
) -> Option<jni::objects::JObjectArray<'local>> {
    use crate::rich_text::{self, Entity, Style};
    let text: String = env.get_string(&text).ok()?.into();
    let mut spans_data = vec![0; env.get_array_length(&spans).ok()? as usize];
    let count = env.get_array_length(&links).ok()? as usize;
    if spans_data.len() != count.checked_mul(3)? {
        return None;
    }
    env.get_int_array_region(&spans, 0, &mut spans_data).ok()?;
    let mut urls = vec![String::new(); count];
    for (i, span) in spans_data.chunks_exact(3).enumerate() {
        if span[0] == 9 {
            let url = env.get_object_array_element(&links, i as jint).ok()?;
            if !url.is_null() {
                let url = env.auto_local(JString::from(url));
                urls[i] = env.get_string(&url).ok()?.into();
            }
        }
    }
    let entities: Vec<_> = spans_data.chunks_exact(3).zip(&urls).filter_map(|(span, url)| {
        let style = match span[0] {
            0 => Style::Bold,
            1 => Style::Italic,
            2 => Style::Underline,
            3 => Style::Strike,
            4 => Style::Code,
            5 => Style::Preformatted,
            6 => Style::Blockquote,
            7 => Style::CollapsedBlockquote,
            8 => Style::Spoiler,
            9 => Style::Link(url),
            _ => return None,
        };
        Some(Entity {
            offset: usize::try_from(span[1]).ok()?,
            length: usize::try_from(span[2]).ok()?,
            style,
        })
    }).collect();
    let markdown = rich_text::markdown(&text, &entities, |key| {
        let bits = match key {
            "bold" => 1 << 0,
            "italic" => 1 << 1,
            "underline" => 1 << 2,
            "strike" => 1 << 3,
            "code" => (1 << 4) | (1 << 5),
            "quote" => 1 << 6,
            "quote_collapsed" => 1 << 7,
            "spoiler" => 1 << 8,
            _ => 0,
        };
        enabled & bits != 0
    });
    let html = rich_text::html(&text, &entities);
    let array = env.new_object_array(2, "java/lang/String", jni::objects::JObject::null()).ok()?;
    let markdown = env.new_string(markdown).ok()?;
    let html = env.new_string(html).ok()?;
    env.set_object_array_element(&array, 0, markdown).ok()?;
    env.set_object_array_element(&array, 1, html).ok()?;
    Some(array)
}

#[no_mangle]
pub extern "system" fn Java_org_telegram_margelet_MargeletRust_firstFreeAccountNative(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    activated: jni::objects::JBooleanArray<'_>,
) -> jint {
    let Ok(count) = env.get_array_length(&activated) else { return -1 };
    let mut values = vec![0; count as usize];
    if env.get_boolean_array_region(&activated, 0, &mut values).is_err() {
        return -1;
    }
    let used: Vec<bool> = values.into_iter().map(|value| value != 0).collect();
    crate::accounts::first_available(&used).map_or(-1, |index| index as jint)
}

#[cfg(target_os = "android")]
mod android;

pub mod deep_link;
pub mod accounts;
pub mod login;
pub mod rich_text;

use std::borrow::Cow;

pub const PLUGIN_EXTENSION: &str = ".sba";

/// Returns the display name for a plugin attachment in the store.
pub fn plugin_name(filename: &str) -> Option<&str> {
    let split = filename.len().checked_sub(PLUGIN_EXTENSION.len())?;
    let (name, extension) = (filename.get(..split)?, filename.get(split..)?);
    extension.eq_ignore_ascii_case(PLUGIN_EXTENSION).then_some(name)
}

#[derive(Clone, Copy, Debug, Default, PartialEq, Eq)]
pub struct StreamerMode {
    pub enabled: bool,
    pub hide_other_phone_numbers: bool,
    pub hide_own_username: bool,
}

impl StreamerMode {
    pub fn phone<'a>(self, formatted: &'a str, owner: i64, account: i64) -> Cow<'a, str> {
        let own = owner != 0 && owner == account;
        mask_if(formatted, self.enabled && (own || self.hide_other_phone_numbers))
    }

    pub fn username<'a>(self, name: &'a str, owner: i64, account: i64) -> Cow<'a, str> {
        let own = owner != 0 && owner == account;
        mask_if(name, self.enabled && own && self.hide_own_username)
    }
}

fn mask_if(value: &str, hide: bool) -> Cow<'_, str> {
    if !hide {
        return Cow::Borrowed(value);
    }
    Cow::Owned(value.chars().map(|ch| {
        if ch.is_alphanumeric() { '•' } else { ch }
    }).collect())
}

#[derive(Clone, Copy, Debug, PartialEq)]
pub struct ComposerSettings {
    pub max_lines: i32,
    pub text_size: f32,
    pub input_on_top: bool,
}

impl Default for ComposerSettings {
    fn default() -> Self {
        Self { max_lines: 6, text_size: 18.0, input_on_top: false }
    }
}

impl ComposerSettings {
    /// A zero or negative value lets the field grow to fit the screen.
    pub fn line_limit(self) -> Option<i32> {
        (self.max_lines > 0).then_some(self.max_lines)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn streamer_mode_masks_only_selected_fields() {
        let mode = StreamerMode { enabled: true, hide_own_username: true, ..Default::default() };
        assert_eq!(mode.phone("+1 (234)", 1, 1).as_ref(), "+• (•••)");
        assert_eq!(mode.phone("+1 (234)", 2, 1).as_ref(), "+1 (234)");
        assert_eq!(mode.username("margy_1", 1, 1).as_ref(), "•••••_•");
        assert_eq!(mode.username("margy_1", 0, 0).as_ref(), "margy_1");
    }

    #[test]
    fn identifies_sba_attachments() {
        assert_eq!(plugin_name("пример.SBA"), Some("пример"));
        assert_eq!(plugin_name("example.marp"), None);
        assert_eq!(plugin_name("💬bb"), None);
    }
}

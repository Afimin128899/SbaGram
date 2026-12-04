/// Parsed destination of a MargyGram link. The Android host opens the result.
#[derive(Clone, Debug, PartialEq, Eq)]
pub enum Destination<'a> {
    Settings,
    Donate,
    Plugins,
    PluginStore,
    Markup,
    Sound,
    Streamer,
    Profile,
    Badges,
    Fonts,
    Updates,
    Wall(&'a str),
    External(&'static str),
    Unknown(String),
}

pub fn parse(url: &str) -> Option<Destination<'_>> {
    let url = url.trim_matches(|ch| ch <= '\u{20}');
    let (scheme, tail) = url.split_once(':')?;
    if !scheme.eq_ignore_ascii_case("margy") {
        return None;
    }
    let tail = tail.trim_start_matches('/');
    let name = segment(tail).to_lowercase();
    let destination = match name.as_str() {
        "" | "settings" | "margy" | "conveniences" | "gifts" => Destination::Settings,
        "donate" => Destination::Donate,
        "plugins" => Destination::Plugins,
        "store" => Destination::PluginStore,
        "markup" | "markdown" | "input" => Destination::Markup,
        "sound" => Destination::Sound,
        "streamer" => Destination::Streamer,
        "profiles" | "profile" => Destination::Profile,
        "badges" => Destination::Badges,
        "fonts" => Destination::Fonts,
        "updates" => Destination::Updates,
        "wall" => Destination::Wall(tail.split_once('/').map_or("", |(_, arg)| segment(arg))),
        "channel" => Destination::External("https://t.me/margygram"),
        "forum" => Destination::External("https://t.me/margeletforum"),
        "source" => Destination::External("https://git.narez.xyz/narezany/MargyGram"),
        "feedback" => Destination::External("https://t.me/margygram?direct"),
        "stickers" => Destination::External("https://t.me/addstickers/MargeletPackMargeletter"),
        "group" => Destination::External("https://t.me/margy_underground"),
        _ => Destination::Unknown(name),
    };
    Some(destination)
}

fn segment(value: &str) -> &str {
    let end = value.find(['/', '?', '#']).unwrap_or(value.len());
    &value[..end]
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn resolves_aliases_and_wall_arguments() {
        assert_eq!(parse("  MARGY:///InPuT  "), Some(Destination::Markup));
        assert_eq!(parse("margy:wall/@Alice?from=chat"), Some(Destination::Wall("@Alice")));
        assert_eq!(parse("margy://wall"), Some(Destination::Wall("")));
        assert_eq!(parse("margy://missing"), Some(Destination::Unknown("missing".into())));
        assert_eq!(parse("https://margygram.com"), None);
    }
}

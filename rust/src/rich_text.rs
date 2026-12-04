//! HTML representation of Telegram message formatting.

use std::{cmp::Reverse, collections::BTreeMap};

#[derive(Clone, Copy, Debug)]
pub enum Style<'a> {
    Bold,
    Italic,
    Underline,
    Strike,
    Code,
    Preformatted,
    Blockquote,
    CollapsedBlockquote,
    Spoiler,
    Link(&'a str),
}

#[derive(Clone, Copy, Debug)]
pub struct Entity<'a> {
    /// Telegram expresses offsets and lengths in UTF-16 code units.
    pub offset: usize,
    pub length: usize,
    pub style: Style<'a>,
}

impl Style<'_> {
    fn tag(self) -> &'static str {
        match self {
            Self::Bold => "b",
            Self::Italic => "i",
            Self::Underline => "u",
            Self::Strike => "s",
            Self::Code | Self::Preformatted => "code",
            Self::Blockquote | Self::CollapsedBlockquote => "blockquote",
            Self::Spoiler => "span",
            Self::Link(_) => "a",
        }
    }

    fn open(self, output: &mut String) {
        output.push('<');
        output.push_str(self.tag());
        match self {
            Self::Spoiler => output.push_str(" style=\"color:transparent;background:#555\""),
            Self::Link(url) => {
                output.push_str(" href=\"");
                escape(output, url, true);
                output.push('"');
            }
            _ => {}
        }
        output.push('>');
    }

    fn close(self, output: &mut String) {
        output.push_str("</");
        output.push_str(self.tag());
        output.push('>');
    }
}

fn escape(output: &mut String, text: &str, attribute: bool) {
    for ch in text.chars() {
        match ch {
            '&' => output.push_str("&amp;"),
            '<' => output.push_str("&lt;"),
            '>' => output.push_str("&gt;"),
            '"' if attribute => output.push_str("&quot;"),
            '\n' if !attribute => output.push_str("<br>"),
            _ => output.push(ch),
        }
    }
}

pub fn html(text: &str, entities: &[Entity<'_>]) -> String {
    render(text, entities, Some, |output, style, opening| {
        if opening {
            style.open(output);
        } else {
            style.close(output);
        }
    }, |output, segment| escape(output, segment, false))
}

/// Produces the plain-text clipboard representation used by the composer.
/// The callback receives the original MargyGram markdown setting key.
pub fn markdown(text: &str, entities: &[Entity<'_>], enabled: impl Fn(&str) -> bool) -> String {
    render(text, entities, |style| {
        let (kind, open, close) = match style {
            Style::Bold => ("bold", "**", "**"),
            Style::Italic => ("italic", "__", "__"),
            Style::Underline => ("underline", "++", "++"),
            Style::Strike => ("strike", "~~", "~~"),
            Style::Code => ("code", "`", "`"),
            Style::Preformatted => ("code", "```", "```"),
            Style::Blockquote => ("quote", ">>", "<<"),
            Style::CollapsedBlockquote => ("quote_collapsed", ">>>", "<<<"),
            Style::Spoiler => ("spoiler", "||", "||"),
            Style::Link(_) => return None,
        };
        enabled(kind).then_some((open, close))
    }, |output, (open, close), opening| {
        output.push_str(if opening { open } else { close });
    }, |output, segment| output.push_str(segment))
}

fn render<'a, Marker: Copy>(
    text: &str,
    entities: &[Entity<'a>],
    marker: impl Fn(Style<'a>) -> Option<Marker>,
    write_marker: impl Fn(&mut String, Marker, bool),
    write_text: impl Fn(&mut String, &str),
) -> String {
    let mut offsets = BTreeMap::new();
    let mut utf16 = 0;
    for (byte, ch) in text.char_indices() {
        offsets.insert(utf16, byte);
        utf16 += ch.len_utf16();
    }
    offsets.insert(utf16, text.len());

    let mut spans = Vec::new();
    let mut boundaries = vec![0, text.len()];
    for entity in entities {
        let Some(end) = entity.offset.checked_add(entity.length) else { continue };
        let (Some(&from), Some(&to)) = (offsets.get(&entity.offset), offsets.get(&end))
            else { continue };
        if from >= to { continue; }
        let Some(marker) = marker(entity.style) else { continue };
        spans.push((from, to, marker));
        boundaries.extend([from, to]);
    }
    spans.sort_by_key(|&(from, to, _)| (from, Reverse(to)));
    boundaries.sort_unstable();
    boundaries.dedup();

    let mut output = String::new();
    let mut open: Vec<usize> = Vec::new();
    for interval in boundaries.windows(2) {
        let from = interval[0];
        let to = interval[1];
        let wanted: Vec<_> = spans.iter().enumerate()
            .filter(|(_, span)| span.0 <= from && from < span.1)
            .map(|(index, _)| index)
            .collect();
        let common = open.iter().zip(&wanted).take_while(|(a, b)| a == b).count();
        for index in open.drain(common..).rev() {
            write_marker(&mut output, spans[index].2, false);
        }
        for &index in &wanted[common..] {
            write_marker(&mut output, spans[index].2, true);
            open.push(index);
        }
        write_text(&mut output, &text[from..to]);
    }
    for index in open.into_iter().rev() {
        write_marker(&mut output, spans[index].2, false);
    }
    output
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn markdown_respects_settings_and_collapsed_quotes() {
        let entities = [
            Entity { offset: 0, length: 3, style: Style::CollapsedBlockquote },
            Entity { offset: 2, length: 1, style: Style::Bold },
        ];
        assert_eq!(markdown("😺!", &entities, |key| key != "bold"), ">>>😺!<<<");
        assert_eq!(markdown("😺!", &entities, |_| true), ">>>😺**!**<<<");
    }

    #[test]
    fn utf16_ranges_and_overlapping_styles() {
        let entities = [
            Entity { offset: 0, length: 3, style: Style::Bold },
            Entity { offset: 2, length: 2, style: Style::Italic },
            Entity { offset: 1, length: 2, style: Style::Underline },
        ];
        assert_eq!(html("😺<&", &entities), "<b>😺<i>&lt;</i></b><i>&amp;</i>");
    }
}

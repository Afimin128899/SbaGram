/// Returns the lowest unused account slot, so an account removed earlier can be reused.
pub fn first_available(activated: &[bool]) -> Option<usize> {
    activated.iter().position(|active| !active)
}

#[cfg(test)]
mod tests {
    use super::first_available;

    #[test]
    fn reuses_a_vacated_slot_among_one_hundred_accounts() {
        let mut activated = vec![true; 100];
        activated[37] = false;
        assert_eq!(first_available(&activated), Some(37));
        activated[37] = true;
        assert_eq!(first_available(&activated), None);
    }
}

//! Tracks one pending login-code request per phone input screen.

pub const CODE_REQUEST_TIMEOUT_MS: u32 = 30_000;
const PENDING: u32 = 1 << 31;

pub fn start(previous: u32) -> u32 {
    (previous.wrapping_add(1) & !PENDING) | PENDING
}

pub fn cancel(state: u32) -> u32 {
    state & !PENDING
}

pub fn finish(state: u32, attempt: u32) -> Option<u32> {
    (state == attempt && state & PENDING != 0).then_some(cancel(state))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn cancelled_attempt_cannot_finish_a_retry() {
        let first = start(0);
        let cancelled = cancel(first);
        assert_eq!(finish(cancelled, first), None);
        let retry = start(cancelled);
        assert_eq!(finish(retry, first), None);
        let completed = finish(retry, retry).unwrap();
        assert_eq!(finish(completed, retry), None);
    }

    #[test]
    fn pending_token_remains_valid_when_counter_wraps() {
        let token = start(u32::MAX);
        assert_eq!(token, PENDING);
        assert_eq!(finish(token, token), Some(0));
    }
}

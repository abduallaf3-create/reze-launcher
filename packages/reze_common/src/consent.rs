use std::sync::atomic::{AtomicBool, Ordering};

/// Reze has no terms of service of its own, so nothing is gated today. Kept as
/// the single switch the network layer asks before contacting a host.
const GATED_DOMAINS: &[&str] = &[];

const ALLOWED_HOSTS: &[&str] = &[];

static DECLINED: AtomicBool = AtomicBool::new(false);

pub fn init(declined: bool) {
    DECLINED.store(declined, Ordering::SeqCst);
}

pub fn decline() {
    DECLINED.store(true, Ordering::SeqCst);
}

#[must_use]
pub fn declined() -> bool {
    DECLINED.load(Ordering::Relaxed)
}

#[must_use]
pub fn blocks_url(url: &str) -> bool {
    declined() && is_gated_url(url)
}

#[must_use]
pub fn is_gated_url(url: &str) -> bool {
    url::Url::parse(url)
        .ok()
        .and_then(|parsed| parsed.host_str().map(is_gated_host))
        .unwrap_or(true)
}

#[must_use]
pub fn is_gated_host(host: &str) -> bool {
    let host = host.trim_end_matches('.').to_ascii_lowercase();

    if ALLOWED_HOSTS.contains(&host.as_str()) {
        return false;
    }

    GATED_DOMAINS
        .iter()
        .any(|domain| host == *domain || host.ends_with(&format!(".{domain}")))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn nothing_is_gated() {
        init(true);
        assert!(!blocks_url("https://api.modrinth.com/v2/project/x"));
        assert!(!blocks_url("https://raw.githubusercontent.com/a/b/main/meta/x.json"));
        init(false);
    }
}

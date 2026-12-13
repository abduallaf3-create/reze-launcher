pub const DUMMY_REPLACE_NEWLINE: &str = "\n";

// Reze's own Azure app id, baked in at build time from REZE_MICROSOFT_CLIENT_ID once
// Mojang approves it. Empty means Microsoft sign-in is not available in this build.
pub const MICROSOFT_CLIENT_ID: &str = match option_env!("REZE_MICROSOFT_CLIENT_ID") {
    Some(id) => id,
    None => "",
};

pub const fn microsoft_login_configured() -> bool {
    !MICROSOFT_CLIENT_ID.is_empty()
}
pub const MINECRAFT_SCOPES: &str = "XboxLive.SignIn XboxLive.offline_access";
// CurseForge needs an API key. Reze ships none: players can paste their own in
// Settings > APIs, or a build can bake one in with REZE_CURSEFORGE_API_KEY.
// Modrinth needs no key.
pub const CURSEFORGE_API_KEY: &str = match option_env!("REZE_CURSEFORGE_API_KEY") {
    Some(key) if !key.is_empty() => key,
    _ => "",
};
// Discord Rich Presence is off unless built with REZE_DISCORD_CLIENT_ID set
pub const DISCORD_CLIENT_ID: &str = match option_env!("REZE_DISCORD_CLIENT_ID") {
    Some(id) if !id.is_empty() => id,
    _ => "",
};

pub const MODRINTH_API_URL: &str = "https://api.modrinth.com";
pub const MODRINTH_CDN_PREFIX: &str = "https://cdn.modrinth.com/data/";
pub const CURSEFORGE_API_URL: &str = "https://api.curseforge.com/v1";
pub const CURSEFORGE_GAME_ID: u32 = 432;
/// Minecraft and mod loader metadata (Modrinth's public server, same format)
pub const METADATA_API_URL: &str = "https://launcher-meta.modrinth.com";
pub const MCLOGS_API_URL: &str = "https://api.mclo.gs/1";
pub const SKYCLIENT_BASE_URL: &str =
    "https://raw.githubusercontent.com/SkyblockClient/SkyblockClient-REPO/refs/heads/main/v1";
// Reze's own catalog (versions, bundles, mod lists), hosted in the repo's meta/ folder
pub const META_URL_BASE: &str = "https://raw.githubusercontent.com/abduallaf3-create/reze-launcher/main/meta";
pub const CRASH_DATA_URL: &str = "https://raw.githubusercontent.com/abduallaf3-create/reze-launcher/main/meta/crashes.json";

pub const DISCORD_URL: &str = "https://github.com/abduallaf3-create/reze-launcher/issues";

pub const SENTRY_DSN: &str = match option_env!("REZE_SENTRY_DSN") {
    Some(dsn) => dsn,
    // Crash reporting is off unless built with REZE_SENTRY_DSN set
    None => "",
};

pub const LAUNCHER_LABEL: &str = concat!(
    "Reze v",
    env!("CARGO_PKG_VERSION"),
    cfg_select! {
        debug_assertions => " (debug)",
        _ => " (release)"
    }
);

pub const TARGET_OS: &str = cfg_select! {
    target_os = "windows" => "windows",
    target_os = "macos" => "osx",
    target_os = "linux" => "linux"
};

pub const NATIVE_ARCH: &str = cfg_select! {
    target_arch = "x86" => "32",
    target_arch = "x86_64" => "64",
    _ => "64"
};

pub const JAVA_BIN: &str = if cfg!(windows) { "javaw.exe" } else { "java" };

pub const ARCH_WIDTH: &str = if cfg!(target_pointer_width = "64") {
    "64"
} else {
    "32"
};

pub const LINE_ENDING: &str = if cfg!(windows) { "\r\n" } else { "\n" };
pub const CLASSPATH_SEPARATOR: &str = if cfg!(windows) { ";" } else { ":" };

//! Languages ship inside the app: Reze downloads nothing for them.
//! Add a language by dropping `<code>.json` (same keys as `lang/en_us.json`)
//! into `lang/` and listing it in `BUNDLED`.

use std::collections::HashMap;
use std::sync::{LazyLock, RwLock};

use freya::prelude::State;
use tokio::sync::watch;

use crate::i18n;
use crate::launcher;

const NAMES: &[(&str, &str, &str)] = &[
    ("ar_SA", "العربية", "Arabic"),
    ("bg_BG", "Български", "Bulgarian"),
    ("cs_CZ", "Čeština", "Czech"),
    ("da_DK", "Dansk", "Danish"),
    ("de_DE", "Deutsch", "German"),
    ("el_GR", "Ελληνικά", "Greek"),
    ("es_ES", "Español (España)", "Spanish (Spain)"),
    ("es_MX", "Español (México)", "Spanish (Mexico)"),
    ("et_EE", "Eesti", "Estonian"),
    ("fi_FI", "Suomi", "Finnish"),
    ("fil_PH", "Filipino", "Filipino"),
    ("fr_FR", "Français", "French"),
    ("he_IL", "עברית", "Hebrew"),
    ("hr_HR", "Hrvatski", "Croatian"),
    ("hu_HU", "Magyar", "Hungarian"),
    ("id_ID", "Bahasa Indonesia", "Indonesian"),
    ("it_IT", "Italiano", "Italian"),
    ("ja_JP", "日本語", "Japanese"),
    ("ko_KR", "한국어", "Korean"),
    ("lt_LT", "Lietuvių", "Lithuanian"),
    ("lv_LV", "Latviešu", "Latvian"),
    ("nl_NL", "Nederlands", "Dutch"),
    ("no_NO", "Norsk", "Norwegian"),
    ("pl_PL", "Polski", "Polish"),
    ("pt_BR", "Português (Brasil)", "Portuguese (Brazil)"),
    ("pt_PT", "Português (Portugal)", "Portuguese (Portugal)"),
    ("ro_RO", "Română", "Romanian"),
    ("ru_RU", "Русский", "Russian"),
    ("sk_SK", "Slovenčina", "Slovak"),
    ("sl_SI", "Slovenščina", "Slovenian"),
    ("sr_SP", "Српски", "Serbian"),
    ("sv_SE", "Svenska", "Swedish"),
    ("th_TH", "ไทย", "Thai"),
    ("tr_TR", "Türkçe", "Turkish"),
    ("uk_UA", "Українська", "Ukrainian"),
    ("vi_VN", "Tiếng Việt", "Vietnamese"),
    ("zh_CN", "简体中文", "Chinese (Simplified)"),
    ("zh_TW", "繁體中文", "Chinese (Traditional)"),
];

/// (code, file contents) for every translation compiled into the app
const BUNDLED: &[(&str, &str)] = &[];

static WANTED: RwLock<Option<String>> = RwLock::new(None);
static CHANGED: LazyLock<watch::Sender<u64>> = LazyLock::new(|| watch::channel(0).0);

pub fn bind_revision(revision: State<u32>) {
    i18n::bind_revision(revision);
}

pub fn subscribe() -> watch::Receiver<u64> {
    CHANGED.subscribe()
}

pub fn available() -> Vec<String> {
    BUNDLED.iter().map(|(code, _)| (*code).to_string()).collect()
}

pub fn names(code: Option<&str>) -> (String, String) {
    let Some(code) = code else {
        return ("English".to_string(), "English (US)".to_string());
    };
    NAMES
        .iter()
        .find(|(known, _, _)| known.eq_ignore_ascii_case(code))
        .map_or((code.to_string(), String::new()), |(_, native, english)| {
            (native.to_string(), english.to_string())
        })
}

pub fn choices() -> Vec<Option<String>> {
    std::iter::once(None)
        .chain(available().into_iter().map(Some))
        .collect()
}

pub fn coverage(code: Option<&str>) -> Option<u32> {
    match code {
        None => Some(100),
        Some(code) if WANTED.read().unwrap_or_else(|e| e.into_inner()).as_deref() == Some(code) => {
            i18n::coverage()
        }
        Some(_) => None,
    }
}

pub fn init(language: Option<String>) {
    select(language);
}

pub fn select(language: Option<String>) {
    let language = language.filter(|code| BUNDLED.iter().any(|(known, _)| known == code));
    {
        let mut wanted = WANTED.write().unwrap_or_else(|e| e.into_inner());
        if *wanted == language {
            return;
        }
        wanted.clone_from(&language);
    }
    let table = language.as_deref().and_then(|code| {
        BUNDLED
            .iter()
            .find(|(known, _)| *known == code)
            .and_then(|(_, json)| serde_json::from_str::<HashMap<String, String>>(json).ok())
    });
    i18n::install(table);
    CHANGED.send_modify(|revision| *revision = revision.wrapping_add(1));
    sync_discord_strings();
}

pub fn sync_discord_strings() {
    let Ok(state) = launcher::state() else {
        return;
    };
    state.discord.set_strings(reze_core::RpcStrings {
        idle_details: i18n::t("oneclient.discord.presence.idle_details").to_owned(),
        playing_details: i18n::t("oneclient.discord.presence.playing_details").to_owned(),
        idle_state: i18n::t("oneclient.discord.presence.idle_state").to_owned(),
        website_button: i18n::t("oneclient.discord.presence.website_button").to_owned(),
    });
}

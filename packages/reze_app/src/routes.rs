use freya::prelude::*;
use freya::router::*;

use crate::i18n::t;
use crate::layout::AppShell;
use crate::layout::ClusterShell;
use crate::layout::OnboardingShell;
use crate::layout::RootLayout;
use crate::layout::SettingsShell;

use crate::view::{
    NotFound, Relocating, Startup,
    app::{
        Clusters, Debug, Home, Stats,
        browser::{Browser, BrowserPackage},
        cluster::{
            ClusterDataPacks, ClusterLitematica, ClusterLogs, ClusterMods, ClusterOverview,
            ClusterScreenshots,
            ClusterSettings, ClusterShaders, ClusterTextures, ClusterWorlds, ProcessLogs,
        },
        settings::{
            SettingsAccounts, SettingsApis, SettingsAppearance, SettingsChangelog,
            SettingsDeveloper, SettingsJava, SettingsLanguage, SettingsLauncher, SettingsMinecraft,
            SettingsStorage, SettingsThemeEditor,
        },
    },
    onboarding::{
        OnboardingAccount, OnboardingBundlePicker, OnboardingBundles, OnboardingLanguage, OnboardingLocation,
        OnboardingMigration, OnboardingPreferences, OnboardingSummary,
        OnboardingWelcome,
    },
};

#[derive(Routable, Debug, Clone, PartialEq)]
#[rustfmt::skip]
pub enum Route {
    #[layout(RootLayout)]
        #[route("/")]
        Startup {},
        #[route("/moving")]
        Relocating {},

        #[layout(OnboardingShell)]
            #[route("/onboarding")]
            OnboardingWelcome {},
            #[route("/onboarding/location")]
            OnboardingLocation {},
            #[route("/onboarding/terms")]
            #[route("/onboarding/migration")]
            OnboardingMigration {},
            #[route("/onboarding/language")]
            OnboardingLanguage {},
            #[route("/onboarding/account")]
            OnboardingAccount {},
            #[route("/onboarding/preferences")]
            OnboardingPreferences {},
            #[route("/onboarding/bundle-picker")]
            OnboardingBundlePicker {},
            #[route("/onboarding/bundles")]
            OnboardingBundles {},
            #[route("/onboarding/summary")]
            OnboardingSummary {},
        #[end_layout]
        
        #[layout(AppShell)]
            #[route("/app")]
            Home {},
            #[route("/app/clusters")]
            Clusters {},

            #[layout(ClusterShell)]
                #[route("/app/clusters/:cluster_id")]
                ClusterOverview { cluster_id: i64 },
                #[route("/app/clusters/:cluster_id/logs")]
                ClusterLogs { cluster_id: i64 },
                #[route("/app/clusters/:cluster_id/process")]
                ProcessLogs { cluster_id: i64 },
                #[route("/app/clusters/:cluster_id/screenshots")]
                ClusterScreenshots { cluster_id: i64 },
                #[route("/app/clusters/:cluster_id/mods")]
                ClusterMods { cluster_id: i64 },
                #[route("/app/clusters/:cluster_id/shaders")]
                ClusterShaders { cluster_id: i64 },
                #[route("/app/clusters/:cluster_id/textures")]
                ClusterTextures { cluster_id: i64 },
                #[route("/app/clusters/:cluster_id/worlds")]
                ClusterWorlds { cluster_id: i64 },
                #[route("/app/clusters/:cluster_id/datapacks")]
                ClusterDataPacks { cluster_id: i64 },
                #[route("/app/clusters/:cluster_id/litematica")]
                ClusterLitematica { cluster_id: i64 },
                #[route("/app/clusters/:cluster_id/settings")]
                ClusterSettings { cluster_id: i64 },
            #[end_layout]

            #[route("/app/browser/:cluster_id/:package_type?:pick_cluster")]
            Browser { cluster_id: i64, package_type: String, pick_cluster: bool },
            #[route("/app/browser/:cluster_id/:package_type/package/:package_id?:add_to_cluster")]
            BrowserPackage {
                cluster_id: i64,
                package_type: String,
                package_id: String,
                add_to_cluster: bool,
            },
            #[route("/app/stats")]
            Stats {},
            #[route("/app/debug")]
            Debug {},

            #[layout(SettingsShell)]
                #[route("/app/settings/appearance")]
                SettingsAppearance {},
                #[route("/app/settings/appearance/theme/:id")]
                SettingsThemeEditor { id: String },
                #[route("/app/settings/minecraft")]
                SettingsMinecraft {},
                #[route("/app/settings/accounts")]
                SettingsAccounts {},
                #[route("/app/settings/launcher")]
                SettingsLauncher {},
                #[route("/app/settings/java")]
                SettingsJava {},
                #[route("/app/settings/storage")]
                SettingsStorage {},
                #[route("/app/settings/apis")]
                SettingsApis {},
                #[route("/app/settings/language")]
                SettingsLanguage {},
                #[route("/app/settings/developer")]
                SettingsDeveloper {},
                #[route("/app/settings/changelog")]
                SettingsChangelog {},
                // #[route("/app/settings/feedback")]
                // SettingsFeedback {},
            #[end_layout]
        #[end_layout]

        #[route("/:..path")]
        NotFound { path: Vec<String> },
}

impl Route {
    pub fn title(&self) -> String {
        let title = match self {
            Route::Startup { .. } => t("reze.routes.startup"),
            Route::Relocating { .. } => t("reze.routes.relocating"),
            Route::OnboardingWelcome { .. } => t("reze.routes.onboarding_welcome"),
            Route::OnboardingLocation { .. } => t("reze.routes.onboarding_location"),
            Route::OnboardingMigration { .. } => t("reze.routes.onboarding_migration"),
            Route::OnboardingLanguage { .. } => t("reze.routes.onboarding_language"),
            Route::OnboardingAccount { .. } => t("reze.routes.onboarding_account"),
            Route::OnboardingPreferences { .. } => t("reze.routes.onboarding_preferences"),
            Route::OnboardingBundlePicker { .. } => {
                t("reze.routes.onboarding_bundle_picker")
            }
            Route::OnboardingBundles { .. } => t("reze.routes.onboarding_bundles"),
            Route::OnboardingSummary { .. } => t("reze.routes.onboarding_summary"),
            Route::Home { .. } => t("reze.routes.home"),
            Route::Clusters { .. } => t("reze.routes.clusters"),
            Route::ClusterOverview { .. } => t("reze.routes.cluster_overview"),
            Route::ClusterLogs { .. } => t("reze.routes.cluster_logs"),
            Route::ProcessLogs { .. } => t("reze.routes.process_logs"),
            Route::ClusterScreenshots { .. } => t("reze.routes.cluster_screenshots"),
            Route::ClusterMods { .. } => t("reze.routes.cluster_mods"),
            Route::ClusterShaders { .. } => t("reze.routes.cluster_shaders"),
            Route::ClusterTextures { .. } => t("reze.routes.cluster_textures"),
            Route::ClusterWorlds { .. } => t("reze.routes.cluster_worlds"),
            Route::ClusterDataPacks { .. } => t("reze.routes.cluster_data_packs"),
            Route::ClusterLitematica { .. } => t("reze.routes.cluster_litematica"),
            Route::ClusterSettings { .. } => t("reze.routes.cluster_settings"),
            Route::Browser { .. } => t("reze.routes.browser"),
            Route::BrowserPackage { .. } => t("reze.routes.browser_package"),
            Route::Stats { .. } => t("reze.routes.stats"),
            Route::Debug { .. } => t("reze.routes.debug"),
            Route::SettingsAppearance { .. } => t("reze.routes.settings_appearance"),
            Route::SettingsThemeEditor { .. } => t("reze.routes.settings_theme_editor"),
            Route::SettingsMinecraft { .. } => t("reze.routes.settings_minecraft"),
            Route::SettingsAccounts { .. } => t("reze.routes.settings_accounts"),
            Route::SettingsLauncher { .. } => t("reze.routes.settings_launcher"),
            Route::SettingsJava { .. } => t("reze.routes.settings_java"),
            Route::SettingsStorage { .. } => t("reze.routes.settings_storage"),
            Route::SettingsApis { .. } => t("reze.routes.settings_apis"),
            Route::SettingsLanguage { .. } => t("reze.routes.settings_language"),
            Route::SettingsDeveloper { .. } => t("reze.routes.settings_developer"),
            Route::SettingsChangelog { .. } => t("reze.routes.settings_changelog"),
            // Route::SettingsFeedback { .. } => "Feedback".to_string(),
            Route::NotFound { .. } => t("reze.routes.not_found"),
        };
        title.to_string()
    }
}

pub fn router() -> impl IntoElement {
    Router::<Route>::new(|| RouterConfig::default().with_initial_path(Route::Startup {}))
}

/// `RouterContext::current` and pushing a `Route` both read a component context, which global
/// tasks don't have, so this only passes route strings
pub fn push_from_global_task(router: &freya::router::RouterContext, route: &Route) {
    let target = route.to_string();
    if router.full_route_string() != target {
        let _ = router.push(freya::router::NavigationTarget::<String>::Internal(target));
    }
}


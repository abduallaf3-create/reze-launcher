use freya::{
    animation::*,
    prelude::*,
    router::{RouterContext, use_route},
};

use crate::theme::{rounded, text_size};
use crate::{
    Route,
    components::{Avatar, HomeStack, Icon, IconType, use_home_stack},
    hooks::{
        settled_or_loading, try_default_account, use_active_cluster_id, use_browser_type,
        use_clusters, use_current_account, use_dispatch,
    },
    i18n::t,
    theme::{self, colors},
    utils::default_cluster,
};

/// Width of the navigation rail on the left of every app page
pub const SIDEBAR_WIDTH_PX: f32 = 84.;
const ITEM_SIZE_PX: f32 = 64.;

#[derive(PartialEq, Clone)]
enum SideTarget {
    Home,
    Versions,
    Route(Route),
}

/// Reze's navigation rail: logo, pages and the account at the bottom
#[derive(PartialEq)]
pub struct AppSidebar;

impl Component for AppSidebar {
    fn render(&self) -> impl IntoElement {
        let intro = use_animation(|conf| {
            conf.on_creation(OnCreation::Run);
            AnimNum::new(0., 1.)
                .time(420)
                .ease(Ease::Out)
                .function(Function::Cubic)
        });
        let eased = intro.get().value();

        let route = use_route::<Route>();
        let stack = use_home_stack();
        let on_versions_page = stack.is_some_and(|s| *s.on_versions.read());
        let at_home = matches!(route, Route::Home {}) && !on_versions_page;
        let at_versions = route == Route::Clusters {}
            || (matches!(route, Route::Home {}) && on_versions_page)
            || is_cluster_route(&route);
        let at_browse = matches!(route, Route::Browser { .. } | Route::BrowserPackage { .. });
        let at_stats = matches!(route, Route::Stats {});
        let at_settings = is_settings_route(&route);

        rect()
            .vertical()
            .content(Content::Flex)
            .width(Size::px(SIDEBAR_WIDTH_PX))
            .height(Size::fill())
            .cross_align(Alignment::Center)
            .padding(Gaps::new(18., 0., 18., 0.))
            .spacing(6.)
            .background(colors::page_elevated().with_a(if colors::is_light() { 235 } else { 215 }))
            .border(
                Border::new()
                    .fill(colors::component_border())
                    .width(1.)
                    .alignment(BorderAlignment::Inner),
            )
            .offset_x((1.0 - eased) * -SIDEBAR_WIDTH_PX)
            .opacity(eased)
            .layer(Layer::OverlayLevel(2))
            .child(logo())
            .child(rect().height(Size::px(14.)))
            .child(SideItem {
                icon: IconType::Home01,
                label: t("reze.components.navbar.home"),
                active: at_home,
                target: SideTarget::Home,
            })
            .child(SideItem {
                icon: IconType::LayersThree01,
                label: t("reze.components.navbar.versions"),
                active: at_versions,
                target: SideTarget::Versions,
            })
            .child(SideItem {
                icon: IconType::SearchMd,
                label: t("reze.components.navbar.browse"),
                active: at_browse,
                target: SideTarget::Route(browse_target()),
            })
            .child(SideItem {
                icon: IconType::BarChartSquare02,
                label: t("reze.components.navbar.stats"),
                active: at_stats,
                target: SideTarget::Route(Route::Stats {}),
            })
            .child(rect().width(Size::fill()).height(Size::flex(1.)))
            .child(SideItem {
                icon: IconType::Settings01,
                label: t("reze.components.navbar.settings"),
                active: at_settings,
                target: SideTarget::Route(Route::SettingsAppearance {}),
            })
            .child(AccountButton)
    }
}

fn logo() -> impl IntoElement {
    brand_badge(46.)
}

/// The Reze mark on a glowing accent tile
pub fn brand_badge(size: f32) -> Rect {
    rect()
        .width(Size::px(size))
        .height(Size::px(size))
        .corner_radius(rounded(size * 0.3))
        .background(
            LinearGradient::new()
                .angle(135.)
                .stop((colors::brand(), 0.))
                .stop((colors::brand_hover(), 100.)),
        )
        .shadow(Shadow::from((0., 6., 18., 0., colors::brand().with_a(90))))
        .center()
        .child(
            Icon::new(IconType::IconLogo)
                .size(size * 0.56)
                .color(colors::on_brand()),
        )
}

fn is_settings_route(route: &Route) -> bool {
    matches!(
        route,
        Route::SettingsAppearance {}
            | Route::SettingsThemeEditor { .. }
            | Route::SettingsMinecraft {}
            | Route::SettingsAccounts {}
            | Route::SettingsLauncher {}
            | Route::SettingsJava {}
            | Route::SettingsStorage {}
            | Route::SettingsApis {}
            | Route::SettingsLanguage {}
            | Route::SettingsDeveloper {}
            | Route::SettingsChangelog {}
    )
}

fn is_cluster_route(route: &Route) -> bool {
    matches!(
        route,
        Route::ClusterOverview { .. }
            | Route::ClusterLogs { .. }
            | Route::ProcessLogs { .. }
            | Route::ClusterScreenshots { .. }
            | Route::ClusterMods { .. }
            | Route::ClusterShaders { .. }
            | Route::ClusterTextures { .. }
            | Route::ClusterWorlds { .. }
            | Route::ClusterDataPacks { .. }
            | Route::ClusterLitematica { .. }
            | Route::ClusterSettings { .. }
    )
}

/// Active cluster, then most recently played, then Versions when there are none
fn browse_target() -> Route {
    let clusters = settled_or_loading(&use_clusters()).unwrap_or_default();
    let active = *use_active_cluster_id().read();
    let package_type = use_browser_type().read().clone();

    match default_cluster(clusters, active) {
        Some(cluster) => Route::Browser {
            cluster_id: cluster.id,
            package_type: crate::view::app::browser::browsable_type(&package_type, &cluster),
            pick_cluster: true,
        },
        None => Route::Clusters {},
    }
}

fn go(target: &SideTarget, active: bool, stack: Option<HomeStack>, at_home_route: bool) {
    match target {
        SideTarget::Route(_) if active => {}
        SideTarget::Route(route) => {
            let _ = RouterContext::get().push(route.clone());
        }
        SideTarget::Home => {
            if let Some(stack) = stack {
                stack.set_open(false);
            }
            if !at_home_route {
                let _ = RouterContext::get().push(Route::Home {});
            }
        }
        SideTarget::Versions => match stack {
            Some(stack) => {
                stack.set_open(true);
                if !at_home_route {
                    let _ = RouterContext::get().push(Route::Home {});
                }
            }
            None => {
                let _ = RouterContext::get().push(Route::Clusters {});
            }
        },
    }
}

#[derive(PartialEq)]
struct SideItem {
    icon: IconType,
    label: &'static str,
    active: bool,
    target: SideTarget,
}

impl Component for SideItem {
    fn render(&self) -> impl IntoElement {
        let mut hovering = use_state(|| false);
        let a11y_id = use_a11y();
        let focused = use_focus(a11y_id);
        let stack = use_home_stack();
        let at_home_route = matches!(use_route::<Route>(), Route::Home {});

        let active = self.active;
        let target = self.target.clone();
        let lit = hovering() || focused().is_focused();

        let glow: f32 = if active { 1. } else { 0. };

        let icon_color = if active {
            colors::brand()
        } else if lit {
            colors::fg_primary()
        } else {
            colors::fg_secondary()
        };
        let background = if active {
            colors::brand().with_a((38. * glow) as u8)
        } else if lit {
            colors::ghost_overlay_hover()
        } else {
            Color::TRANSPARENT
        };

        rect()
            .vertical()
            .width(Size::px(ITEM_SIZE_PX))
            .height(Size::px(ITEM_SIZE_PX - 6.))
            .main_align(Alignment::Center)
            .cross_align(Alignment::Center)
            .spacing(4.)
            .corner_radius(rounded(14.))
            .background(background)
            .a11y_id(a11y_id)
            .a11y_focusable(true)
            .a11y_role(AccessibilityRole::Button)
            .cursor(CursorIcon::Pointer)
            .on_pointer_over(move |_| hovering.set(true))
            .on_pointer_out(move |_| hovering.set(false))
            .on_press(move |e: Event<PressEventData>| {
                e.prevent_default();
                go(&target, active, stack, at_home_route);
            })
            .child(
                rect()
                    .position(Position::new_absolute().left(-10.).top(16.))
                    .width(Size::px(4.))
                    .height(Size::px(26. * glow))
                    .corner_radius(rounded(2.))
                    .background(colors::brand()),
            )
            .child(Icon::new(self.icon).size(22.).color(icon_color))
            .child(
                label()
                    .text(self.label)
                    .font_size(text_size(11.))
                    .font_weight(if active {
                        FontWeight::SEMI_BOLD
                    } else {
                        FontWeight::MEDIUM
                    })
                    .color(if active { colors::fg_primary() } else { icon_color })
                    .max_lines(1),
            )
    }
}

#[derive(PartialEq)]
struct AccountButton;

impl Component for AccountButton {
    fn render(&self) -> impl IntoElement {
        let mut hovering = use_state(|| false);
        let current_account = use_current_account();
        let dispatch = use_dispatch();
        let account_uuid = try_default_account(&current_account)
            .map(|account| account.id.to_string())
            .unwrap_or_else(|| uuid::Uuid::nil().to_string());

        rect()
            .width(Size::px(48.))
            .height(Size::px(48.))
            .margin(Gaps::new(8., 0., 0., 0.))
            .corner_radius(rounded(14.))
            .padding(4.)
            .background(if hovering() {
                colors::ghost_overlay_hover()
            } else {
                Color::TRANSPARENT
            })
            .border(
                Border::new()
                    .fill(if hovering() {
                        colors::brand()
                    } else {
                        colors::component_border()
                    })
                    .width(1.)
                    .alignment(BorderAlignment::Inner),
            )
            .cursor(CursorIcon::Pointer)
            .center()
            .on_pointer_over(move |_| hovering.set(true))
            .on_pointer_out(move |_| hovering.set(false))
            .on_press(move |_| dispatch.toggle_control_center())
            .child(
                rect()
                    .corner_radius(rounded(10.))
                    .overflow(Overflow::Clip)
                    .child(Avatar::new(account_uuid).width(Size::px(38.)).height(Size::px(38.))),
            )
            .child(
                rect()
                    .position(Position::new_absolute().bottom(-4.).right(-4.))
                    .width(Size::px(18.))
                    .height(Size::px(18.))
                    .corner_radius(rounded(9.))
                    .background(theme::colors::page_elevated())
                    .border(
                        Border::new()
                            .fill(theme::colors::component_border())
                            .width(1.)
                            .alignment(BorderAlignment::Inner),
                    )
                    .layer(Layer::Relative(3))
                    .center()
                    .child(
                        Icon::new(IconType::Settings02)
                            .size(12.)
                            .color(theme::colors::fg_secondary()),
                    ),
            )
    }
}

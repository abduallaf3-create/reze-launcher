use freya::{
    animation::*,
    prelude::*,
    router::use_route,
};

use crate::theme::{rounded, text_size};
use crate::{
    Route,
    components::{HomeStack, Icon, IconType, use_home_stack},
    hooks::{
        use_dispatch,
        use_notifications_snapshot,
    },
    i18n::t,
    theme,
};

const NAVBAR_INTRO_MS: u64 = 460;
const NAVBAR_SIDE_PADDING_PX: f32 = 40.;

#[derive(PartialEq)]
pub struct Navbar;

impl Component for Navbar {
    fn render(&self) -> impl IntoElement {
        let mut navbar_width = use_state(|| 0f32);
        let intro = use_animation(|conf| {
            conf.on_creation(OnCreation::Run);
            AnimNum::new(0., 1.)
                .time(NAVBAR_INTRO_MS)
                .ease(Ease::Out)
                .function(Function::Cubic)
        });
        let eased = intro.get().value();
        let slide = (1.0 - eased) * -theme::NAVBAR_HEIGHT_PX;

        let over_art = home_page_in_view(&use_route::<Route>(), use_home_stack());

        rect()
            .width(Size::fill())
            .height(Size::px(theme::NAVBAR_HEIGHT_PX))
            .position(Position::new_absolute().top(0.).left(0.))
            .layer(Layer::OverlayLevel(2))
            .child(
                rect()
                    .width(Size::fill())
                    .height(Size::fill())
                    .horizontal()
                    .content(Content::Flex)
                    .cross_align(Alignment::Center)
                    .padding(Gaps::new_symmetric(0.0, NAVBAR_SIDE_PADDING_PX))
                    .offset_y(slide)
                    .opacity(eased)
                    .on_sized(move |event: Event<SizedEventData>| {
                        let next = event.data().area.width();
                        if (*navbar_width.peek() - next).abs() > 0.5 {
                            navbar_width.set(next);
                        }
                    })
                    .child(NavbarRight { over_art }),
            )
            .child(
                rect()
                    .window_drag()
                    .width(Size::window_percent(100.))
                    .height(Size::px(theme::NAVBAR_HEIGHT_PX))
                    .position(Position::new_absolute().top(0.).left(0.).right(0.)),
            )
    }
}

/// Home's art is only behind the navbar while the home page (not the versions page
/// it scrolls into) is in view
fn home_page_in_view(route: &Route, stack: Option<HomeStack>) -> bool {
    matches!(route, Route::Home {}) && !stack.is_some_and(|stack| *stack.on_versions.read())
}

#[derive(PartialEq)]
struct NavbarRight {
    over_art: bool,
}

impl Component for NavbarRight {
    fn render(&self) -> impl IntoElement {
        let foreground = self.over_art.then(theme::colors::on_art);
        let dispatch = use_dispatch();
        let unread = use_notifications_snapshot().unread_count();


        let notif_dispatch = dispatch.clone();
        let open_notifications = move |_| {
            notif_dispatch.toggle_notification_center();
        };


        rect()
            .horizontal()
            .width(Size::flex(1.0))
            .main_align(Alignment::End)
            .cross_align(Alignment::Center)
            .spacing(8.)
            .child(
                super::navbar_button(foreground)
                    .tooltip(t("reze.components.navbar.notifications"))
                    .child(notification_bell(unread))
                    .on_press(open_notifications),
            )
            .child(super::window_controls_with(
                foreground,
                super::close_launcher,
            ))
    }
}

fn notification_bell(unread: usize) -> impl IntoElement {
    rect()
        .width(Size::px(20.))
        .height(Size::px(20.))
        .child(Icon::new(IconType::Bell01).size(20.))
        .maybe_child((unread > 0).then(|| {
            rect()
                .position(Position::new_absolute().top(-4.).right(-4.))
                .width(Size::px(16.))
                .height(Size::px(16.))
                .corner_radius(rounded(8.))
                .background(theme::colors::danger())
                .layer(Layer::Relative(3))
                .center()
                .child(
                    label()
                        .text(if unread > 9 {
                            "9+".to_string()
                        } else {
                            unread.to_string()
                        })
                        .font_size(text_size(10.))
                        .font_weight(FontWeight::SEMI_BOLD)
                        .color(theme::colors::fg_primary()),
                )
                .into_element()
        }))
}

package dev.enodia.spaces.demo;

final class DemoNavigation {
    interface Host {
        void render();
        void openContactConversation(String id);
        boolean openAssistant(String id);
        boolean beginPublication(String id);
        boolean canOpenPublication(String id);
        void showRouteInformation(String route);
        void showRouteMenu(String id);
    }

    private final DemoState state;
    private final Host host;

    DemoNavigation(DemoState state, Host host) {
        this.state = state;
        this.host = host;
    }

    void open(String route) {
        String[] fields = route.split(":", 2);
        String destination = fields[0];
        String id = fields.length > 1 ? fields[1] : "";
        switch (destination) {
            case "home":
                state.home.home();
                break;
            case "spaces":
            case "space":
                state.home.open(HomeSession.Page.SPACES, id);
                break;
            case "chats":
                state.home.open(HomeSession.Page.CHATS, "");
                break;
            case "contacts":
                state.home.open(HomeSession.Page.CONTACTS, "");
                break;
            case "chat":
                host.openContactConversation(id);
                return;
            case "profile":
                state.home.open(HomeSession.Page.PROFILE, id.isEmpty() ? "self" : id);
                break;
            case "assistant":
                if (!host.openAssistant(id)) {
                    return;
                }
                break;
            case "settings":
                state.home.open(HomeSession.Page.SETTINGS, "");
                break;
            case "reply-bots":
                if (state.profiles.previewId != null) {
                    return;
                }
                state.profiles.replyBots.begin();
                state.home.open(HomeSession.Page.REPLY_BOTS, "");
                break;
            case "live":
                state.home.open(HomeSession.Page.LIVE, "");
                break;
            case "live-focus":
                if (state.home.current().page != HomeSession.Page.LIVE) {
                    return;
                }
                state.reading.liveFocusPost(state.reading.livePost());
                state.home.open(HomeSession.Page.LIVE_FOCUS, "");
                break;
            case "compose-publication":
                if (!host.beginPublication(id)) {
                    return;
                }
                state.home.open(HomeSession.Page.COMPOSE_PUBLICATION, "");
                break;
            case "post":
                if (!host.canOpenPublication(id)) {
                    return;
                }
                state.home.open(HomeSession.Page.POST, id);
                break;
            case "article":
                if (!host.canOpenPublication(id)) {
                    return;
                }
                state.home.open(HomeSession.Page.ARTICLE, id);
                break;
            case "discussion":
                if (!host.canOpenPublication(id)) {
                    return;
                }
                state.home.open(HomeSession.Page.DISCUSSION, id);
                break;
            case "saved":
            case "collection":
                state.saved.mode = "collection".equals(destination) ? SavedSession.Mode.LISTS : SavedSession.Mode.ALL;
                state.saved.activeList = "collection".equals(destination) ? id : null;
                state.saved.query = "";
                state.saved.type = SavedSession.MaterialType.ALL;
                state.home.open(HomeSession.Page.SAVED, "");
                break;
            case "gift-catalog":
                state.home.open(HomeSession.Page.GIFT_CATALOG, id);
                break;
            case "profile-gifts":
                state.home.open(HomeSession.Page.PROFILE_GIFTS, id.isEmpty() ? "personal" : id);
                break;
            case "gift":
                if (!id.contains(":")) {
                    return;
                }
                state.home.open(HomeSession.Page.PROFILE_GIFT, id);
                break;
            case "space-gifts":
                state.home.open(HomeSession.Page.SPACE_GIFTS, id.contains(":") ? id : id + ":owned");
                break;
            case "extension":
                if (!"cocoon".equals(id)) {
                    return;
                }
                state.cocoon.resetNavigation();
                state.home.open(HomeSession.Page.COCOON, "");
                break;
            case "info":
                host.showRouteInformation(route);
                return;
            case "menu":
                host.showRouteMenu(id);
                return;
            default:
                return;
        }
        host.render();
    }

}

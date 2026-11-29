package dev.enodia.spaces.demo;

import android.content.Context;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

import dev.enodia.spaces.ui.R;
import dev.enodia.spaces.ui.gifts.GiftScreens;
import dev.enodia.spaces.ui.gifts.GiftScreens.Item;
import dev.enodia.spaces.ui.gifts.GiftScreens.Placement;
import dev.enodia.spaces.ui.gifts.GiftScreens.Placements;

/** Resolves gallery routes from the same session that draws profile and contact decorations. */
final class ProfileGiftFlow {
    interface Host {
        void back();
        void open(String route);
        void replace(String route);
        void render();
    }

    private final Context context;
    private final IdentityData data;
    private final ProfileSession session;
    private final Host host;
    private final GiftScreens screens;

    ProfileGiftFlow(Context context, IdentityData data, ProfileSession session, Host host) {
        this.context = context;
        this.data = data;
        this.session = session;
        this.host = host;
        screens = new GiftScreens(context, key -> IdentityData.drawable(context, key),
                context.getResources().getFont(dev.enodia.spaces.demo.R.font.lora));
    }

    View gallery(String profileId) {
        IdentityData.Profile profile = data.profile(profileId);
        if (!canOpen(profile)) {
            return unavailable();
        }
        List<Item> items = new ArrayList<>();
        for (IdentityData.Gift gift : session.gifts(data, profile)) {
            if (session.canSeeGift(profile, gift, false)) {
                items.add(item(gift));
            }
        }
        View screen = screens.gallery(context.getString(R.string.gifts_ui_title),
                session.fields(profile).name, items, host::back,
                giftId -> host.open(detailRoute(profile.id, giftId)), null, null);
        restoreScroll(screen, "gallery:" + profileId);
        return screen;
    }

    View detail(String profileId, String giftId) {
        IdentityData.Profile profile = data.profile(profileId);
        if (!canOpen(profile)) {
            return unavailable();
        }
        List<IdentityData.Gift> owned = session.gifts(data, profile);
        List<IdentityData.Gift> visible = new ArrayList<>();
        int index = -1;
        for (IdentityData.Gift gift : owned) {
            if (session.canSeeGift(profile, gift, true)) {
                if (gift.id.equals(giftId)) {
                    index = visible.size();
                }
                visible.add(gift);
            }
        }
        if (index < 0) {
            return unavailable();
        }

        IdentityData.Gift gift = visible.get(index);
        Placements controls = null;
        if (session.canManageGifts(profile)) {
            controls = new Placements(session.presentation(profile), session.onShowcase(gift),
                    gift.id.equals(session.giftId(profile, Placement.AVATAR)),
                    gift.id.equals(session.giftId(profile, Placement.NAME)));
        }
        IdentityData.Space author = data.space(gift.authorSpaceId);
        Runnable authorAction = author != null && author.publicSpace ? () -> host.open("space:" + author.id) : null;
        View screen = screens.detail(item(gift), index, visible.size(), controls, host::back,
                step(profileId, visible, index - 1), step(profileId, visible, index + 1), authorAction,
                (placement, enabled) -> {
                    session.setGiftPlacement(profile, owned, gift, placement, enabled);
                    host.render();
                });
        restoreScroll(screen, "detail:" + profileId + ":" + giftId);
        return screen;
    }

    private Runnable step(String profileId, List<IdentityData.Gift> items, int nextIndex) {
        if (nextIndex < 0 || nextIndex >= items.size()) {
            return null;
        }
        String route = detailRoute(profileId, items.get(nextIndex).id);
        return () -> host.replace(route);
    }

    private View unavailable() {
        return screens.notice(context.getString(R.string.gifts_ui_title),
                context.getString(R.string.gifts_ui_unavailable), host::back);
    }

    private boolean canOpen(IdentityData.Profile profile) {
        IdentityData.Privacy privacy = session.privacy(profile);
        return session.canManageGifts(profile) || privacy.gifts && privacy.wall && privacy.permits(null);
    }

    private void restoreScroll(View screen, String key) {
        screens.retainScroll(screen, session.giftScreenScroll.getOrDefault(key, 0),
                offset -> session.giftScreenScroll.put(key, offset));
    }

    private Item item(IdentityData.Gift gift) {
        return new Item(gift.id, gift.title, gift.author, gift.artwork, data.giftTint(gift.artwork));
    }

    static String detailRoute(String profileId, String giftId) {
        return "gift:" + profileId + ":" + giftId;
    }
}

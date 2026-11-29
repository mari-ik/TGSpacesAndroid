package dev.enodia.spaces.demo;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import dev.enodia.spaces.ui.menu.ConceptPopup;

import dev.enodia.spaces.ui.gifts.GiftArtworkView;
import dev.enodia.spaces.ui.gifts.GiftItem;
import dev.enodia.spaces.ui.gifts.GiftScreens;
import dev.enodia.spaces.ui.gifts.GiftShowcaseView;
import dev.enodia.spaces.ui.gifts.ShowcaseTheme;
import dev.enodia.spaces.ui.identity.IdentityPresentation;
import dev.enodia.spaces.ui.space.SpaceViews;

/** Space-specific gift data adapted to the same screens and showcase used by profiles. */
final class SpaceGiftFlow {
    interface Host {
        void back();
        void open(String route);
        void replace(String route);
        void render();

        boolean claimSpaceGift(String giftId, String productId);
    }

    private static final int STORE_BACKGROUND = 0xff111315;
    private static final int STORE_SURFACE = 0xff15191b;
    private static final int STORE_TEXT = 0xffe8ecee;
    private static final int STORE_MUTED = 0xffa4acb1;
    private static final int STORE_ACCENT = 0xff99d6e8;
    private static final int STORE_ACTION = 0xff377d91;

    private final Context context;
    private final SpaceGiftData data;
    private final SpaceGiftSession session;
    private final SpaceData spaces;
    private final SpaceSession spaceSession;
    private final Host host;
    private final GiftScreens screens;
    private final NumberFormat numbers;
    private boolean claiming;

    SpaceGiftFlow(Context context, SpaceGiftData data, SpaceGiftSession session, SpaceData spaces,
                  SpaceSession spaceSession, Host host) {
        this.context = context;
        this.data = data;
        this.session = session;
        this.spaces = spaces;
        this.spaceSession = spaceSession;
        this.host = host;
        this.screens = new GiftScreens(context, this::artwork, context.getResources().getFont(R.font.lora));
        numbers = NumberFormat.getIntegerInstance(context.getResources().getConfiguration().getLocales().get(0));
    }

    View showcase(String spaceId) {
        SpaceData.Space space = spaces.space(spaceId);
        if (!hasAccess(space)) {
            return null;
        }
        SpaceGiftData.Inventory inventory = data.inventory(spaceId);
        SpaceGiftSession.Display display = session.display(inventory);
        List<GiftItem> items = new ArrayList<>();
        for (SpaceGiftData.Owned gift : inventory.owned) {
            if (display.showcased(gift)) {
                SpaceGiftData.Product product = data.product(gift.designId);
                items.add(new GiftItem(gift.id, product.name, product.author));
            }
        }
        if (items.isEmpty()) {
            return null;
        }
        GiftShowcaseView showcase = new GiftShowcaseView(context);
        showcase.setCompact(true);
        showcase.setTheme(new ShowcaseTheme(0x871b1f23, STORE_TEXT, STORE_MUTED, 0x20ffffff, 0));
        showcase.setHeading(get(R.string.space_gift_gallery));
        showcase.setLabels(get(R.string.space_gift_see_all), get(R.string.space_gift_author),
                get(R.string.space_gift_empty_showcase));
        showcase.setArtworkProvider((image, item) -> {
            SpaceGiftData.Owned gift = inventory.find(item.getId());
            image.setImageDrawable(gift == null ? null : artwork(data.product(gift.designId).artwork));
        });
        showcase.setGifts(items);
        showcase.setScrollOffset(display.scroll);
        showcase.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) { }

            @Override
            public void onViewDetachedFromWindow(View view) {
                display.scroll = showcase.getScrollOffset();
            }
        });
        showcase.setListener(new GiftShowcaseView.Listener() {
            @Override
            public void onGiftClick(String giftId) {
                open(spaceId, "detail", giftId);
            }

            @Override
            public void onViewAll() {
                open(spaceId, "owned", "");
            }
        });
        return showcase;
    }

    View brandPreview(String spaceId) {
        SpaceData.Space space = spaces.space(spaceId);
        List<SpaceGiftData.Product> collection = data.brand(spaceId);
        if (!hasAccess(space) || collection.isEmpty()) {
            return null;
        }
        SpaceViews ui = ui(space);
        LinearLayout card = ui.card();
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(ui.dp(5), ui.dp(2), ui.dp(6), ui.dp(2));
        card.setMinimumHeight(ui.dp(30));
        GradientDrawable edge = new GradientDrawable();
        edge.setColor(0xff25241f);
        edge.setCornerRadius(ui.dp(18));
        edge.setStroke(ui.dp(1), 0xff6d5d36);
        card.setBackground(edge);
        for (int i = 0; i < Math.min(collection.size(), 3); i++) {
            ImageView gift = new GiftArtworkView(context);
            gift.setImageDrawable(artwork(collection.get(i).artwork));
            gift.setScaleType(ImageView.ScaleType.FIT_CENTER);
            gift.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ui.dp(22), ui.dp(22));
            if (i > 0) {
                params.setMarginStart(-ui.dp(12));
            }
            card.addView(gift, params);
        }
        String label = get(R.string.space_gift_brand);
        TextView text = ui.text(label + "  ›", 10, 0xffecd28c, true);
        text.setPadding(ui.dp(6), 0, ui.dp(2), 0);
        card.addView(text, new LinearLayout.LayoutParams(-2, -2));
        card.setFocusable(true);
        card.setContentDescription(label);
        card.setOnClickListener(view -> open(spaceId, "brand", ""));
        return card;
    }

    IdentityPresentation identity(String spaceId) {
        SpaceData.Space space = spaces.space(spaceId);
        SpaceGiftData.Inventory inventory = data.inventory(spaceId);
        SpaceGiftSession.Display display = session.display(inventory);
        String name = hasAccess(space) ? displayArtwork(inventory, display.nameId) : "";
        String avatar = hasAccess(space) ? displayArtwork(inventory, display.avatarId) : "";
        return new IdentityPresentation(space.name, space.logo, name, avatar, "", space.accent);
    }

    View view(String spaceId, String screen, String id) {
        SpaceData.Space space = spaces.space(spaceId);
        if (!hasAccess(space)) {
            return unavailable(space);
        }
        switch (screen) {
            case "owned":
                return ownedGallery(space);
            case "detail":
                return ownedDetail(space, id);
            case "brand":
                return brandGallery(space);
            case "product":
            case "claim":
                SpaceGiftData.Product product = data.brandProduct(space.id, id);
                return product == null ? unavailable(space) : product(space, product, "claim".equals(screen));
            case "received":
                return received(space, id);
            default:
                return unavailable(space);
        }
    }

    private View ownedGallery(SpaceData.Space space) {
        List<GiftScreens.Item> items = new ArrayList<>();
        for (SpaceGiftData.Owned gift : visibleOwned(space)) {
            SpaceGiftData.Product product = data.product(gift.designId);
            items.add(item(gift.id, product, ownedCaption(space, gift)));
        }
        return screens.gallery(get(R.string.space_gift_gallery), space.name, items, host::back,
                id -> open(space.id, "detail", id), () -> host.open("gift-catalog"),
                get(R.string.space_gift_choose));
    }

    private View ownedDetail(SpaceData.Space space, String id) {
        List<SpaceGiftData.Owned> gifts = visibleOwned(space);
        for (int index = 0; index < gifts.size(); index++) {
            SpaceGiftData.Owned owned = gifts.get(index);
            if (!owned.id.equals(id)) {
                continue;
            }
            SpaceGiftData.Product product = data.product(owned.designId);
            SpaceGiftSession.Display display = session.display(data.inventory(space.id));
            boolean manage = spaceSession.canManage(space);
            GiftScreens.Placements placement = manage ? new GiftScreens.Placements(identity(space.id),
                    display.showcased(owned), owned.id.equals(display.avatarId), owned.id.equals(display.nameId)) : null;
            Runnable previous = index == 0 ? null : browseOwned(space.id, gifts.get(index - 1).id);
            Runnable next = index == gifts.size() - 1 ? null : browseOwned(space.id, gifts.get(index + 1).id);
            return screens.detail(item(owned.id, product, product.author), index, gifts.size(), placement,
                    host::back, previous, next, () -> host.open("space:" + product.authorId),
                    (target, enabled) -> {
                        if (spaceSession.canManage(space)) {
                            display.place(owned, target, enabled);
                            host.render();
                        }
                    });
        }
        return unavailable(space);
    }

    private Runnable browseOwned(String spaceId, String id) {
        return () -> host.replace(route(spaceId, "detail", id));
    }

    private List<SpaceGiftData.Owned> visibleOwned(SpaceData.Space space) {
        SpaceGiftData.Inventory inventory = data.inventory(space.id);
        SpaceGiftSession.Display display = session.display(inventory);
        List<SpaceGiftData.Owned> result = new ArrayList<>();
        for (SpaceGiftData.Owned owned : inventory.owned) {
            if (spaceSession.canManage(space) || display.visible(owned)) {
                result.add(owned);
            }
        }
        return result;
    }

    private String ownedCaption(SpaceData.Space space, SpaceGiftData.Owned owned) {
        SpaceGiftSession.Display display = session.display(data.inventory(space.id));
        if (spaceSession.canManage(space) && !display.visible(owned)) {
            return get(R.string.space_gift_hidden);
        }
        if (owned.serial > 0) {
            return numberLabel(owned.serial);
        }
        if (owned.anonymous) {
            return get(R.string.space_gift_anonymous);
        }
        return owned.sender.isEmpty() ? get(R.string.space_gift_received) : get(R.string.space_gift_from, owned.sender);
    }

    View catalog(String giftId, Consumer<Boolean> openTelegram) {
        SpaceViews ui = storeUi();
        BrandScreen screen = new BrandScreen(ui, get(R.string.telegram_gift_catalog_title));
        SpaceGiftData.Product gift = giftId.isEmpty() ? null : data.telegramPreviewGift(giftId);
        if (gift != null) {
            LinearLayout hero = ui.column();
            hero.setGravity(Gravity.CENTER_HORIZONTAL);
            int artSize = Math.min(176, Math.max(118, context.getResources().getConfiguration().screenWidthDp / 2));
            hero.addView(storeArtwork(gift), new LinearLayout.LayoutParams(ui.dp(artSize), ui.dp(artSize)));
            ui.add(hero, centered(ui, gift.name, 21, STORE_TEXT, true), 5);
            ui.add(hero, centered(ui, gift.caption, 13, STORE_MUTED, false), 7);
            ui.add(screen.body, hero, 4);
        }
        LinearLayout gateway = ui.column();
        gateway.setPadding(ui.dp(13), ui.dp(12), ui.dp(13), ui.dp(12));
        gateway.setBackground(outline(ui, 0xff1a2024, 0x239ac7d6, 16));
        if (gift == null) {
            ui.add(gateway, ui.hubText(get(R.string.telegram_gift_catalog_heading), 17, STORE_TEXT, 650), 0);
        }
        ui.add(gateway, ui.hubText(get(R.string.telegram_gift_catalog_caption), 12, STORE_MUTED, 450),
                gift == null ? 6 : 0);
        TextView purchase = centered(ui, get(R.string.telegram_gift_catalog_buy), 13, STORE_TEXT, true);
        purchase.setMinHeight(ui.dp(40));
        purchase.setBackground(new RippleDrawable(ColorStateList.valueOf(0x28ffffff),
                rounded(ui, STORE_ACTION, 20), null));
        purchase.setFocusable(true);
        purchase.setOnClickListener(anchor -> ConceptPopup.actionMenu(context, anchor,
                get(R.string.telegram_gift_catalog_buy), java.util.Arrays.asList(
                        new ConceptPopup.Action(get(R.string.telegram_gift_for_self),
                                R.drawable.space_ui_user, () -> openTelegram.accept(true)),
                        new ConceptPopup.Action(get(R.string.telegram_gift_for_someone),
                                R.drawable.space_ui_users, () -> openTelegram.accept(false)))));
        ui.add(gateway, purchase, 11);
        ui.add(screen.body, gateway, gift == null ? 0 : 15);

        if (gift == null) {
            ui.add(screen.body, ui.hubText(get(R.string.telegram_gift_catalog_examples), 14, STORE_TEXT, 600), 16);
            GridLayout grid = new GridLayout(context);
            int columns = context.getResources().getConfiguration().screenWidthDp >= 560 ? 4 : 3;
            grid.setColumnCount(columns);
            grid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
            List<SpaceGiftData.Product> examples = data.telegramCatalogPreview();
            for (int index = 0; index < examples.size(); index++) {
                SpaceGiftData.Product item = examples.get(index);
                View card = brandCard(ui, item, null, () -> host.open("gift-catalog:" + item.id));
                addCatalogCard(ui, grid, card, index, columns);
            }
            ui.add(screen.body, grid, 5);
        }
        return screen.root;
    }

    private void addCatalogCard(SpaceViews ui, GridLayout grid, View card, int index, int columns) {
        GridLayout.LayoutParams position = new GridLayout.LayoutParams(
                GridLayout.spec(index / columns, GridLayout.FILL),
                GridLayout.spec(index % columns, GridLayout.FILL, 1f));
        position.width = 0;
        position.setMargins(ui.dp(3), ui.dp(4), ui.dp(3), ui.dp(4));
        grid.addView(card, position);
    }

    private View brandGallery(SpaceData.Space space) {
        SpaceViews ui = storeUi();
        BrandScreen screen = new BrandScreen(ui);
        ui.add(screen.body, ui.text(get(R.string.space_gift_brand), 18, STORE_TEXT, true), 0);
        ui.add(screen.body, ui.text(space.name, 11, STORE_MUTED, false), 5);

        List<SpaceGiftData.Collection> collections = data.collections(space.id);
        if (collections.isEmpty()) {
            addBrandProducts(ui, screen.body, space.id, data.brand(space.id));
        } else {
            for (SpaceGiftData.Collection collection : collections) {
                ui.add(screen.body, ui.hubText(collection.name, 16, STORE_TEXT, 600), 14);
                addBrandProducts(ui, screen.body, space.id, collection.products);
            }
        }
        return screen.root;
    }

    private void addBrandProducts(SpaceViews ui, LinearLayout body, String spaceId,
                                  List<SpaceGiftData.Product> products) {
        GridLayout grid = new GridLayout(context);
        grid.setColumnCount(2);
        grid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
        for (int index = 0; index < products.size(); index++) {
            SpaceGiftData.Product product = products.get(index);
            View card = brandCard(ui, product, price(product), () -> open(spaceId, "product", product.id));
            addCatalogCard(ui, grid, card, index, 2);
        }
        ui.add(body, grid, 9);
    }

    private View brandCard(SpaceViews ui, SpaceGiftData.Product product, String callout, Runnable open) {
        int tint = product.tint;
        LinearLayout card = ui.column();
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(ui.dp(7), ui.dp(6), ui.dp(7), ui.dp(8));
        GradientDrawable surface = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{mix(STORE_SURFACE, tint, .11f), STORE_SURFACE});
        surface.setCornerRadius(ui.dp(18));
        surface.setStroke(ui.dp(1), mix(STORE_SURFACE, tint, .17f));
        card.setBackground(new RippleDrawable(ColorStateList.valueOf(0x20ffffff), surface, null));

        ImageView art = storeArtwork(product);
        card.addView(art, new LinearLayout.LayoutParams(-1, ui.dp(98)));
        TextView name = screens.listingTitle(product.name, tint);
        ui.add(card, name, 2);
        if (callout != null) {
            TextView price = centered(ui, callout, 11, STORE_TEXT, true);
            price.setMinHeight(ui.dp(27));
            price.setPadding(ui.dp(4), ui.dp(3), ui.dp(4), ui.dp(3));
            price.setBackground(rounded(ui, mix(STORE_SURFACE, tint, .20f), 11));
            ui.add(card, price, 4);
        }
        card.setFocusable(true);
        card.setContentDescription(product.name);
        card.setOnClickListener(view -> open.run());
        return card;
    }

    private View product(SpaceData.Space space, SpaceGiftData.Product product, boolean confirming) {
        SpaceViews ui = storeUi();
        BrandScreen screen = new BrandScreen(ui);
        LinearLayout hero = ui.column();
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView art = storeArtwork(product);
        int artSize = Math.min(184, Math.max(131, context.getResources().getConfiguration().screenWidthDp / 2));
        hero.addView(art, new LinearLayout.LayoutParams(ui.dp(artSize), ui.dp(artSize)));
        ui.add(hero, centered(ui, product.name, 22, STORE_TEXT, true), 4);
        TextView author = centered(ui, product.author, 12, STORE_ACCENT, false);
        author.setMinHeight(ui.dp(32));
        author.setFocusable(true);
        author.setOnClickListener(view -> host.open("space:" + product.authorId));
        ui.add(hero, author, 0);
        TextView description = centered(ui, product.caption, 13, STORE_MUTED, false);
        description.setMaxWidth(ui.dp(274));
        description.setLineSpacing(ui.dp(3), 1f);
        hero.addView(description, new LinearLayout.LayoutParams(-2, -2));
        int remaining = session.remaining(product);
        if (product.limited) {
            String stock = remaining > 0
                    ? get(R.string.space_gift_remaining, numbers.format(remaining), numbers.format(product.supply))
                    : get(R.string.space_gift_sold_out);
            TextView supply = centered(ui, stock, 11, STORE_MUTED, false);
            supply.setPadding(ui.dp(9), ui.dp(5), ui.dp(9), ui.dp(5));
            supply.setBackground(rounded(ui, STORE_SURFACE, 14));
            LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-2, -2);
            position.topMargin = ui.dp(9);
            hero.addView(supply, position);
        }
        ui.add(screen.body, hero, 4);
        if (remaining != 0) {
            LinearLayout checkout = ui.column();
            checkout.setPadding(ui.dp(11), ui.dp(10), ui.dp(11), ui.dp(11));
            checkout.setBackground(rounded(ui, STORE_SURFACE, 19));
            TextView mode = centered(ui, get(confirming ? R.string.space_gift_local_demo : R.string.space_gift_keep),
                    12, STORE_ACCENT, true);
            mode.setMinHeight(ui.dp(31));
            mode.setBackground(rounded(ui, mix(STORE_SURFACE, STORE_ACCENT, .12f), 12));
            ui.add(checkout, mode, 0);
            ui.add(checkout, centered(ui, get(R.string.space_gift_personal), 11, STORE_MUTED, false), 9);
            String action = get(confirming ? R.string.space_gift_confirm : R.string.space_gift_claim);
            TextView acquire = centered(ui, confirming ? action : price(product), 13, STORE_TEXT, true);
            acquire.setContentDescription(action);
            acquire.setMinHeight(ui.dp(41));
            acquire.setBackground(new RippleDrawable(ColorStateList.valueOf(0x28ffffff),
                    rounded(ui, STORE_ACTION, 23), null));
            acquire.setFocusable(true);
            acquire.setOnClickListener(view -> {
                if (confirming) {
                    claim(space, product);
                } else {
                    open(space.id, "claim", product.id);
                }
            });
            ui.add(checkout, acquire, 10);
            ui.add(screen.body, checkout, 17);
        }
        return screen.root;
    }

    private final class BrandScreen {
        final LinearLayout root;
        final LinearLayout body;

        BrandScreen(SpaceViews ui) {
            this(ui, get(R.string.space_gift_gallery));
        }

        BrandScreen(SpaceViews ui, String subtitle) {
            root = ui.column();
            root.setBackgroundColor(STORE_BACKGROUND);
            LinearLayout header = ui.line();
            header.setPadding(ui.dp(7), 0, ui.dp(12), 0);
            header.setMinimumHeight(ui.dp(54));
            header.addView(ui.iconButton(R.drawable.identity_ic_back, get(R.string.space_gift_back),
                    STORE_TEXT, host::back), new LinearLayout.LayoutParams(ui.dp(38), ui.dp(38)));
            ImageView mark = new ImageView(context);
            mark.setImageResource(dev.enodia.spaces.ui.R.drawable.dashboard_telegram_mark);
            mark.setScaleType(ImageView.ScaleType.FIT_CENTER);
            mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams markSize = new LinearLayout.LayoutParams(ui.dp(22), ui.dp(22));
            markSize.setMarginStart(ui.dp(4));
            markSize.setMarginEnd(ui.dp(8));
            header.addView(mark, markSize);
            LinearLayout title = ui.column();
            title.addView(ui.hubText("Telegram", 17, STORE_TEXT, 650));
            title.addView(ui.hubText(subtitle, 10, STORE_MUTED, 500));
            header.addView(title, new LinearLayout.LayoutParams(-2, -2));
            root.addView(header);
            View divider = new View(context);
            divider.setBackgroundColor(0x1ae8ecf0);
            root.addView(divider, new LinearLayout.LayoutParams(-1, ui.dp(1)));
            ScrollView scroll = new ScrollView(context);
            scroll.setClipToPadding(false);
            scroll.setVerticalScrollBarEnabled(false);
            body = ui.column();
            body.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(22));
            scroll.addView(body, new ScrollView.LayoutParams(-1, -2));
            root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        }
    }

    private SpaceViews storeUi() {
        return new SpaceViews(context, STORE_BACKGROUND, STORE_ACCENT,
                dev.enodia.spaces.ui.style.ConceptTypography.family(context));
    }

    private ImageView storeArtwork(SpaceGiftData.Product product) {
        ImageView image = new GiftArtworkView(context);
        image.setImageDrawable(artwork(product.artwork));
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private TextView centered(SpaceViews ui, String label, int size, int color, boolean strong) {
        TextView result = ui.hubText(label, size, color, strong ? 620 : 450);
        result.setGravity(Gravity.CENTER);
        return result;
    }

    private String price(SpaceGiftData.Product product) {
        if (session.remaining(product) == 0) {
            return get(R.string.space_gift_sold_out);
        }
        return product.stars > 0 ? get(R.string.space_gift_claim_price, numbers.format(product.stars))
                : get(R.string.space_gift_claim);
    }

    private static GradientDrawable rounded(SpaceViews ui, int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(ui.dp(radius));
        return shape;
    }

    private static GradientDrawable outline(SpaceViews ui, int color, int stroke, int radius) {
        GradientDrawable shape = rounded(ui, color, radius);
        shape.setStroke(ui.dp(1), stroke);
        return shape;
    }

    private static int mix(int base, int tint, float amount) {
        float rest = 1f - amount;
        int red = Math.round(android.graphics.Color.red(base) * rest + android.graphics.Color.red(tint) * amount);
        int green = Math.round(android.graphics.Color.green(base) * rest + android.graphics.Color.green(tint) * amount);
        int blue = Math.round(android.graphics.Color.blue(base) * rest + android.graphics.Color.blue(tint) * amount);
        return android.graphics.Color.rgb(red, green, blue);
    }

    private void claim(SpaceData.Space space, SpaceGiftData.Product product) {
        if (claiming || !hasAccess(space) || !space.id.equals(product.authorId)) {
            return;
        }
        claiming = true;
        SpaceGiftSession.Claim claim = session.claim(product,
                gained -> host.claimSpaceGift(gained.id, product.id));
        if (claim == null) {
            claiming = false;
            Toast.makeText(context, get(R.string.space_gift_unavailable), Toast.LENGTH_SHORT).show();
            return;
        }
        host.replace(route(space.id, "received", claim.id));
    }

    private View received(SpaceData.Space space, String id) {
        SpaceGiftSession.Claim claim = session.receipt(id);
        SpaceGiftData.Product product = claim == null ? null : data.brandProduct(space.id, claim.productId);
        if (product == null) {
            return unavailable(space);
        }
        SpaceViews ui = ui(space);
        SpaceViews.Screen screen = screen(ui, R.string.space_gift_claim_done);
        LinearLayout card = ui.card();
        showProduct(ui, card, product);
        if (claim.serial > 0) {
            ui.add(card, ui.caption(numberLabel(claim.serial)), 8);
        }
        ui.add(card, ui.caption(get(R.string.space_gift_receipt_caption)), 8);
        ui.add(screen.body, card, 10);
        ui.primary(screen.body, get(R.string.space_gift_open_gift), () -> host.open("gift:personal:" + claim.id));
        return screen.root;
    }

    private void showProduct(SpaceViews ui, LinearLayout card, SpaceGiftData.Product product) {
        Drawable art = artwork(product.artwork);
        if (art != null) {
            ui.cover(card, art, product.name, null);
        }
        ui.add(card, ui.title(product.name), 12);
        ui.add(card, ui.button(product.author, () -> host.open("space:" + product.authorId)), 3);
        ui.add(card, ui.caption(product.caption), 7);
    }

    private View unavailable(SpaceData.Space space) {
        SpaceViews ui = ui(space);
        SpaceViews.Screen screen = screen(ui, R.string.space_gift_gallery);
        ui.add(screen.body, ui.caption(get(R.string.space_gift_unavailable)), 10);
        return screen.root;
    }

    private SpaceViews.Screen screen(SpaceViews ui, int title) {
        return ui.screen(get(title), get(R.string.space_gift_back), host::back, "", null);
    }

    private SpaceViews ui(SpaceData.Space space) {
        return new SpaceViews(context, space.background, space.accent);
    }

    private String displayArtwork(SpaceGiftData.Inventory inventory, String id) {
        SpaceGiftData.Owned gift = inventory.find(id);
        return gift == null ? "" : data.product(gift.designId).artwork;
    }

    Drawable artwork(String key) {
        return IdentityData.drawable(context, key);
    }

    private boolean hasAccess(SpaceData.Space space) {
        return space.isPublic || spaceSession.isMember(space);
    }

    private GiftScreens.Item item(String id, SpaceGiftData.Product product, String author) {
        return new GiftScreens.Item(id, product.name, author, product.artwork, product.tint);
    }

    private String numberLabel(int serial) {
        return get(R.string.space_gift_number, numbers.format(serial));
    }

    private void open(String spaceId, String screen, String id) {
        host.open(route(spaceId, screen, id));
    }

    private static String route(String spaceId, String screen, String id) {
        return "space-gifts:" + spaceId + ":" + screen + (id.isEmpty() ? "" : ":" + id);
    }

    private String get(int resource, Object... args) {
        return args.length == 0 ? context.getString(resource) : context.getString(resource, args);
    }
}

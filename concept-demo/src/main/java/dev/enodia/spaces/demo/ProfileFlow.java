package dev.enodia.spaces.demo;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.StateListDrawable;
import android.graphics.drawable.shapes.RoundRectShape;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.enodia.spaces.ui.feed.PublicationCard;
import dev.enodia.spaces.ui.gifts.GiftItem;
import dev.enodia.spaces.ui.gifts.GiftScreens.Placement;
import dev.enodia.spaces.ui.gifts.GiftShowcaseView;
import dev.enodia.spaces.ui.gifts.ShowcaseTheme;
import dev.enodia.spaces.ui.identity.IdentityMark;
import dev.enodia.spaces.ui.identity.IdentityPresentation;
import dev.enodia.spaces.ui.menu.ConceptPopup;

import static dev.enodia.spaces.demo.ProfilePalette.ACCENT;
import static dev.enodia.spaces.demo.ProfilePalette.ACCENT_STRONG;
import static dev.enodia.spaces.demo.ProfilePalette.BACKGROUND;
import static dev.enodia.spaces.demo.ProfilePalette.PRIMARY;
import static dev.enodia.spaces.demo.ProfilePalette.PROFILE_GLASS;
import static dev.enodia.spaces.demo.ProfilePalette.PROFILE_KIND_GLASS;
import static dev.enodia.spaces.demo.ProfilePalette.PROFILE_MENU_GLASS;
import static dev.enodia.spaces.demo.ProfilePalette.SECONDARY;
import static dev.enodia.spaces.demo.ProfilePalette.blend;
import static dev.enodia.spaces.demo.ProfileSession.Section;

final class ProfileFlow {
    interface Host {
        void render();
        void back();
        void open(String route);
        AssistantSummary personalAssistantSummary(Context context);
        void choosePersonalAssistant();
        void onOwnedProfileSelected(String profileId);

        default View publicationCard(String id) {
            return null;
        }

        default List<String> authoredWallPosts(String profileId, boolean owner) {
            return Collections.emptyList();
        }

        default View publicationActions(String id) {
            return null;
        }
    }

    static final class AssistantSummary {
        final String name;
        final String status;
        final String artwork;

        AssistantSummary(String name, String status, String artwork) {
            this.name = name;
            this.status = status;
            this.artwork = artwork;
        }
    }

    private final Context context;
    private final IdentityData data;
    private final ProfileSession session;
    private final Host host;
    private AlertDialog wallDialog;
    private ProfilePalette palette;
    private ProfileWidgets widgets;

    ProfileFlow(Context context, IdentityData data, ProfileSession session, Host host) {
        this.context = context;
        this.data = data;
        this.session = session;
        this.host = host;
    }

    private void setPalette(int tint) {
        palette = new ProfilePalette(tint);
        widgets = new ProfileWidgets(context, palette);
    }

    private ProfilePrivacyFlow privacy() {
        return new ProfilePrivacyFlow(context, data, session, host, widgets);
    }

    View view(String profileId) {
        if (session.mainProfileDraft != null) {
            setPalette(0);
            return new MainProfileEditor(context, data, session, host, widgets).view();
        }
        if (session.subprofileDraft != null) {
            return new SubprofileEditor(context, data, session, host).view();
        }
        IdentityData.Profile profile = session.profile(data, session.viewedId(profileId));
        IdentityPresentation presentation = session.presentation(profile);
        setPalette(profile.subprofile ? presentation.tint : 0);
        IdentityData.Privacy privacy = session.privacy(profile);
        boolean preview = profile.id.equals(session.previewId);
        boolean owner = profile.owned && !preview;
        Section section = profile.subprofile ? Section.ABOUT
                : session.sections.getOrDefault(profile.id, Section.WALL);

        if (!owner && (section == Section.ASSISTANT || section == Section.SPACES && !privacy.spaces)) {
            section = Section.WALL;
        }

        LinearLayout root = widgets.column();
        root.setBackgroundColor(BACKGROUND);
        if (preview || !"self".equals(profileId)) {
            root.addView(toolbar(profile, preview), widgets.full());
        }
        ScrollView scroll = new ScrollView(context);
        scroll.setClipToPadding(false);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout body = widgets.column();
        body.setPadding(widgets.dp(14), widgets.dp(12), widgets.dp(14), widgets.dp(18));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));

        if (!owner && !privacy.permits(null)) {
            body.addView(widgets.card(R.string.identity_profile_closed, widgets.label(R.string.identity_profile_closed_description)), widgets.full());
        } else {
            body.addView(header(profile, presentation, owner, preview), widgets.full());
            if (!profile.subprofile) {
                body.addView(shortcuts(profile, owner, privacy, section), widgets.spaced(8, 0));
                body.addView(tabs(profile, section), widgets.spaced(12, 0));
            }
            body.addView(section(profile, owner, privacy, section), widgets.spaced(10, 0));
        }

        String scrollKey = profile.id + ":" + section + ":" + preview;
        int previousPosition = session.scroll.getOrDefault(scrollKey, 0);
        scroll.post(() -> {
            scroll.scrollTo(0, previousPosition);
            scroll.setOnScrollChangeListener((view, x, y, previousX, previousY) ->
                    session.scroll.put(scrollKey, y));
        });
        if (owner && section == Section.WALL) {
            root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View view) {
                    ProfileSession.WallDraft draft = session.wallDraft(profile.id);
                    if (draft != null) {
                        view.post(() -> {
                            if (view.isAttachedToWindow() && session.wallDraft(profile.id) == draft) {
                                composeWallNote(draft);
                            }
                        });
                    }
                }

                @Override public void onViewDetachedFromWindow(View view) {
                    if (wallDialog != null) {
                        wallDialog.dismiss();
                    }
                }
            });
        }
        return root;
    }

    View settings() {
        if (session.mainProfileDraft != null) {
            setPalette(0);
            return new MainProfileEditor(context, data, session, host, widgets).view();
        }
        if (session.subprofileDraft != null) {
            return new SubprofileEditor(context, data, session, host).view();
        }
        IdentityData.Profile profile = session.profile(data, session.selectedId);
        IdentityPresentation identity = session.presentation(profile);
        setPalette(profile.subprofile ? identity.tint : 0);
        LinearLayout root = widgets.column();
        root.setBackgroundColor(palette.background);
        LinearLayout bar = widgets.horizontal();
        bar.setMinimumHeight(widgets.dp(52));
        bar.setPadding(widgets.dp(14), 0, widgets.dp(12), 0);
        ImageView mark = new ImageView(context);
        mark.setImageResource(dev.enodia.spaces.ui.R.drawable.dashboard_telegram_mark);
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        bar.addView(mark, widgets.square(18));
        LinearLayout titles = widgets.column();
        titles.setPadding(widgets.dp(6), 0, 0, 0);
        titles.addView(widgets.text("Telegram", 16, PRIMARY, true), widgets.full());
        titles.addView(widgets.text(widgets.label(R.string.identity_settings_title), 10, SECONDARY, false), widgets.full());
        bar.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        ImageButton more = widgets.iconButton("more", R.string.identity_profile_menu, null);
        more.setOnClickListener(anchor -> menu(profile, anchor, true));
        bar.addView(more, widgets.square(34));
        root.addView(bar, widgets.full());
        View separator = new View(context);
        separator.setBackgroundColor(0x1affffff);
        root.addView(separator, new LinearLayout.LayoutParams(-1, widgets.dp(1)));

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout body = widgets.column();
        body.setPadding(widgets.dp(13), widgets.dp(14), widgets.dp(13), widgets.dp(14));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));

        LinearLayout chooser = widgets.horizontal();
        chooser.setMinimumHeight(widgets.dp(76));
        chooser.setPadding(widgets.dp(11), 0, widgets.dp(12), 0);
        chooser.setBackground(widgets.clickable(palette.glass, 18));
        chooser.setContentDescription(widgets.label(R.string.identity_profile_choose) + ", " + identity.name);
        chooser.setOnClickListener(this::choose);
        View avatar = IdentityMark.avatar(context, identity.withGifts("", ""), widgets::artwork, 45);
        avatar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        chooser.addView(avatar, widgets.square(45));
        LinearLayout fields = widgets.column();
        fields.addView(widgets.text(identity.name, 15, PRIMARY, true), widgets.full());
        fields.addView(widgets.text(session.fields(profile).occupation, 11, SECONDARY, false), widgets.spaced(2, 0));
        TextView kind = widgets.text(widgets.label(profile.subprofile ? R.string.identity_profile_subprofile
                : R.string.identity_privacy_main_profile), 9, palette.accent, true);
        kind.setPadding(widgets.dp(5), widgets.dp(2), widgets.dp(5), widgets.dp(2));
        kind.setBackground(widgets.panel(blend(palette.glass, palette.accent, .13f), 8));
        fields.addView(kind, widgets.fit());
        LinearLayout.LayoutParams stretch = new LinearLayout.LayoutParams(0, -2, 1);
        stretch.setMarginStart(widgets.dp(11));
        chooser.addView(fields, stretch);
        chooser.addView(widgets.icon("down", SECONDARY), widgets.square(14));
        body.addView(chooser, widgets.full());

        int audience;
        switch (session.privacy(profile).audience) {
            case CONTACTS: audience = R.string.identity_profile_my_contacts; break;
            case NOBODY: audience = R.string.identity_profile_nobody; break;
            default: audience = R.string.identity_profile_everyone; break;
        }
        LinearLayout actions = widgets.column();
        actions.setPadding(widgets.dp(3), widgets.dp(5), widgets.dp(3), widgets.dp(5));
        actions.setBackground(widgets.panel(palette.glass, 18));
        actions.addView(settingsRow(R.string.identity_settings_edit, R.string.identity_settings_fields,
                R.drawable.identity_ic_edit, () -> edit(profile)), widgets.full());
        actions.addView(settingsRow(R.string.identity_profile_privacy, audience,
                R.drawable.space_ui_lock, () -> privacy().show(profile)), widgets.full());
        body.addView(actions, widgets.spaced(14, 0));
        return root;
    }

    private View settingsRow(int title, int subtitle, int glyph, Runnable action) {
        LinearLayout row = widgets.horizontal();
        row.setMinimumHeight(widgets.dp(48));
        row.setPadding(widgets.dp(8), 0, widgets.dp(10), 0);
        row.setBackground(widgets.clickable(Color.TRANSPARENT, 13));
        row.setOnClickListener(view -> action.run());
        ImageView image = new ImageView(context);
        image.setImageResource(glyph);
        image.setColorFilter(palette.icon);
        image.setPadding(widgets.dp(7), widgets.dp(7), widgets.dp(7), widgets.dp(7));
        image.setBackground(widgets.panel(blend(palette.glass, palette.icon, .09f), 10));
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(image, widgets.square(29));
        LinearLayout labels = widgets.column();
        labels.addView(widgets.text(widgets.label(title), 13, PRIMARY, true), widgets.full());
        labels.addView(widgets.text(widgets.label(subtitle), 10, SECONDARY, false), widgets.spaced(2, 0));
        LinearLayout.LayoutParams stretch = new LinearLayout.LayoutParams(0, -2, 1);
        stretch.setMarginStart(widgets.dp(10));
        row.addView(labels, stretch);
        row.addView(widgets.icon("arrow", SECONDARY), widgets.square(11));
        return row;
    }

    private View toolbar(IdentityData.Profile profile, boolean preview) {
        LinearLayout bar = widgets.horizontal();
        bar.setPadding(widgets.dp(4), 0, widgets.dp(4), 0);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(widgets.iconButton("back", R.string.identity_profile_back,
                preview ? this::exitPreview : host::back), widgets.square(48));
        int title = preview ? R.string.identity_profile_guest_view
                : profile.subprofile ? R.string.identity_profile_subprofile : R.string.identity_profile_title;
        bar.addView(widgets.text(widgets.label(title), 17, PRIMARY, true), new LinearLayout.LayoutParams(0, -2, 1f));
        if (preview) {
            bar.addView(widgets.button(R.string.identity_profile_finish_preview, false, this::exitPreview), widgets.fit());
        }
        return bar;
    }

    private View header(IdentityData.Profile profile, IdentityPresentation presentation,
                        boolean owner, boolean preview) {
        ProfileSession.Fields fields = session.fields(profile);
        LinearLayout header = widgets.column();
        header.setGravity(Gravity.CENTER_HORIZONTAL);
        header.setPadding(widgets.dp(14), widgets.dp(15), widgets.dp(14), widgets.dp(12));
        FrameLayout surface = new FrameLayout(context);
        int roleTint = 0;
        if (profile.owned && profile.subprofile) {
            roleTint = presentation.tint == profile.presentation.tint ? profile.headerTint : presentation.tint;
        }
        surface.setBackground(profileHeaderSurface(roleTint));
        surface.addView(header, new FrameLayout.LayoutParams(-1, -2));
        if (owner) {
            ImageButton menu = widgets.iconButton("more", R.string.identity_profile_menu, null);
            menu.setOnClickListener(view -> menu(profile, view, false));
            menu.setBackground(widgets.clickable(PROFILE_MENU_GLASS, 25));
            FrameLayout.LayoutParams position = new FrameLayout.LayoutParams(widgets.dp(44), widgets.dp(44), Gravity.TOP | Gravity.END);
            position.topMargin = widgets.dp(5);
            position.setMarginEnd(widgets.dp(8));
            surface.addView(menu, position);
        }

        List<IdentityData.Gift> gifts = profile.subprofile ? Collections.emptyList()
                : session.gifts(data, profile);
        IdentityData.Gift avatarGift = placedGift(gifts, session.giftId(profile, Placement.AVATAR));
        IdentityData.Gift nameGift = placedGift(gifts, session.giftId(profile, Placement.NAME));
        IdentityData.Profile related = relatedProfile(profile, owner, preview);
        boolean stacked = profile.subprofile || related != null;
        int avatarSize = 72;
        View avatar = heroAvatar(profile, presentation, related, avatarGift, owner, stacked, avatarSize);
        int slotHeight = avatar.getLayoutParams().height;
        header.addView(avatar, new LinearLayout.LayoutParams(avatar.getLayoutParams().width, slotHeight));
        int nameGap = stacked ? 7 : Math.max(1, 7 - Math.round((slotHeight - widgets.dp(avatarSize))
                / context.getResources().getDisplayMetrics().density));
        IdentityPresentation name = profile.subprofile
                ? presentation.withGifts("", "") : presentation;
        header.addView(IdentityMark.profileName(context, name, widgets::artwork, 20, PRIMARY,
                nameGift == null ? null : nameGift.title, giftAction(profile, nameGift)), widgets.spaced(nameGap, 0));
        header.addView(widgets.center(fields.occupation, 12, palette.subtle), widgets.spaced(3, 0));
        if (profile.subprofile && profile.owned) {
            TextView kind = widgets.text(widgets.label(R.string.identity_profile_subprofile), 10, ACCENT, true);
            kind.setPadding(widgets.dp(7), widgets.dp(3), widgets.dp(7), widgets.dp(3));
            kind.setBackground(widgets.panel(PROFILE_KIND_GLASS, 10));
            LinearLayout.LayoutParams position = widgets.fit();
            position.topMargin = widgets.dp(5);
            header.addView(kind, position);
        } else if (!profile.subprofile && !fields.username.isEmpty()) {
            header.addView(widgets.center("@" + fields.username, 11, SECONDARY), widgets.spaced(1, 0));
        }
        if ((profile.subprofile || !profile.owned) && !fields.bio.equals(fields.occupation) && !fields.bio.isEmpty()) {
            header.addView(widgets.center(fields.bio, 14, palette.subtle), widgets.spaced(12, 0));
        }
        if (!profile.owned) {
            String kind = widgets.label(profile.subprofile ? R.string.identity_profile_subprofile
                    : R.string.identity_privacy_main_profile);
            String badge = profile.savedContact ? widgets.label(R.string.identity_profile_in_contacts) + " · " + kind : kind;
            header.addView(widgets.center(badge, 12, SECONDARY), widgets.spaced(10, 0));
        }

        LinearLayout actions = widgets.horizontal();
        Button primary = widgets.button(owner ? R.string.identity_profile_edit : R.string.identity_profile_message, true,
                owner ? () -> edit(profile) : () -> host.open("chat:" + profile.id));
        primary.setEnabled(!preview);
        primary.setTextColor(Color.WHITE);
        primary.setTextSize(13);
        primary.setBackground(widgets.primaryAction());
        primary.setMinHeight(widgets.dp(36));
        Drawable primaryGlyph = widgets.glyph(owner ? "edit" : "chat", Color.WHITE);
        if (primaryGlyph != null) {
            LinearLayout pill = widgets.horizontal();
            pill.setGravity(Gravity.CENTER);
            pill.setBackground(widgets.primaryAction());
            ImageView symbol = new ImageView(context);
            symbol.setImageDrawable(primaryGlyph);
            symbol.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            pill.addView(symbol, widgets.square(16));
            TextView text = widgets.center(primary.getText().toString(), 13, Color.WHITE);
            text.setPadding(widgets.dp(6), 0, 0, 0);
            pill.addView(text, widgets.fit());
            pill.setEnabled(!preview);
            if (!preview) {
                pill.setOnClickListener(view -> primary.performClick());
            }
            actions.addView(pill, new LinearLayout.LayoutParams(0, widgets.dp(38), 1));
        } else {
            actions.addView(primary, new LinearLayout.LayoutParams(0, widgets.dp(38), 1));
        }
        if (owner) {
            ImageButton share = widgets.iconButton("share", R.string.identity_profile_share, () -> share(profile));
            share.setBackground(widgets.clickable(PROFILE_GLASS, 24));
            LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(widgets.dp(44), widgets.dp(38));
            position.setMarginStart(widgets.dp(8));
            actions.addView(share, position);
        } else if (!preview) {
            addAction(actions, "video", R.string.identity_profile_video, () -> offlineCall(R.string.identity_profile_video));
            addAction(actions, "phone", R.string.identity_profile_call, () -> offlineCall(R.string.identity_profile_call));
        }
        header.addView(actions, widgets.spaced(11, 0));
        return surface;
    }

    private Drawable profileHeaderSurface(int roleTint) {
        float radius = widgets.dp(25);
        ShapeDrawable overlay = new ShapeDrawable(new RoundRectShape(
                new float[]{radius, radius, radius, radius, radius, radius, radius, radius}, null, null));
        overlay.setShaderFactory(new ShapeDrawable.ShaderFactory() {
            @Override public Shader resize(int width, int height) {
                if (width <= 0 || height <= 0) {
                    return null;
                }
                return roleTint == 0 ? profileHeaderGlow(width, height) : roleHeaderGradient(width, height, roleTint);
            }
        });
        return new LayerDrawable(new Drawable[]{widgets.panel(PROFILE_GLASS, 25), overlay});
    }

    private Shader profileHeaderGlow(int width, int height) {
        // Web: ellipse at 90% 0%, cyan at 11%, fully transparent at the 72% stop.
        RadialGradient glow = new RadialGradient(0, 0, 1, translucent(ACCENT, 28),
                translucent(ACCENT, 0), Shader.TileMode.CLAMP);
        float centerX = width * .90f;
        float farthestCorner = (float) Math.sqrt(2) * .72f;
        Matrix ellipse = new Matrix();
        ellipse.setScale(centerX * farthestCorner, height * farthestCorner);
        ellipse.postTranslate(centerX, 0);
        glow.setLocalMatrix(ellipse);
        return glow;
    }

    private Shader roleHeaderGradient(int width, int height, int roleTint) {
        // CSS 125deg points 35deg below the horizontal; the endpoints are 14% and 17% opaque.
        double angle = Math.toRadians(35);
        float horizontal = (float) Math.cos(angle);
        float vertical = (float) Math.sin(angle);
        float halfSpan = (width * horizontal + height * vertical) / 2;
        float offsetX = halfSpan * horizontal;
        float offsetY = halfSpan * vertical;
        return new LinearGradient(width / 2f - offsetX, height / 2f - offsetY,
                width / 2f + offsetX, height / 2f + offsetY,
                translucent(ACCENT_STRONG, 36), translucent(roleTint, 43), Shader.TileMode.CLAMP);
    }

    private static int translucent(int color, int alpha) {
        return (color & 0x00ffffff) | (alpha << 24);
    }

    private View heroAvatar(IdentityData.Profile profile, IdentityPresentation presentation,
                            IdentityData.Profile related, IdentityData.Gift gift,
                            boolean owner, boolean stacked, int size) {
        FrameLayout slot = new FrameLayout(context);
        slot.setClipChildren(false);
        int diameter = widgets.dp(size);
        int stackOffset = stacked ? widgets.dp(24) : 0;
        int top = stacked ? widgets.dp(12) : 0;
        boolean switchPair = !owner && related != null;
        int controlOverhang = owner || switchPair ? widgets.dp(3) : 0;
        View front;
        if (profile.subprofile) {
            FrameLayout ring = new FrameLayout(context);
            ring.setLayoutParams(new FrameLayout.LayoutParams(diameter, diameter));
            ring.setBackground(widgets.panel(GradientDrawable.Orientation.TL_BR,
                    new int[]{palette.accent, palette.cover}, size));
            int face = size - 4;
            ring.addView(IdentityMark.avatar(context, presentation.withGifts("", ""), widgets::artwork, face),
                    new FrameLayout.LayoutParams(widgets.dp(face), widgets.dp(face), Gravity.CENTER));
            front = ring;
        } else {
            front = IdentityMark.profileAvatar(context, presentation, widgets::artwork, size,
                    gift == null ? null : gift.title, giftAction(profile, gift));
        }
        int frontWidth = front.getLayoutParams().width;
        int frontHeight = front.getLayoutParams().height;
        int padding = (frontWidth - diameter) / 2;
        int trailing = Math.max(padding, controlOverhang);
        int leftInset = stacked ? Math.max(0, padding - stackOffset) : trailing;
        int left = leftInset + stackOffset;
        int bottom = Math.max(frontHeight, diameter + (owner || switchPair ? widgets.dp(1) : 0));
        slot.setLayoutParams(new LinearLayout.LayoutParams(left + diameter + trailing, top + bottom));
        if (stacked) {
            int rear = 63;
            slot.addView(relatedAvatar(related, rear), at(widgets.dp(rear), widgets.dp(rear), leftInset, 0));
        }
        slot.addView(front, at(frontWidth, frontHeight, left - padding, top));
        if (owner || switchPair) {
            int controlSize = widgets.dp(24);
            ImageView control = widgets.icon(owner ? "down" : "swap", PRIMARY);
            int fill = palette.control;
            GradientDrawable glass = widgets.panel((fill & 0x00ffffff) | 0x94000000, 12);
            glass.setStroke(widgets.dp(1), palette.tinted ? palette.border : 0x41dbe6eb);
            control.setBackground(glass);
            control.setPadding(widgets.dp(5), widgets.dp(5), widgets.dp(5), widgets.dp(5));
            slot.addView(control, at(controlSize, controlSize, left + diameter - controlSize + controlOverhang,
                    top + diameter - controlSize + widgets.dp(1)));
            slot.setBackground(widgets.clickable(Color.TRANSPARENT, 44));
            if (owner) {
                slot.setContentDescription(widgets.label(R.string.identity_profile_choose) + ", " + presentation.name);
                slot.setOnClickListener(this::choose);
            } else {
                int destination = related.subprofile ? R.string.identity_profile_return_subprofile
                        : R.string.identity_profile_open_main;
                slot.setContentDescription(widgets.label(destination));
                slot.setOnClickListener(view -> {
                    session.previewRelated(related.id);
                    host.render();
                });
            }
            front.setImportantForAccessibility(gift == null ? View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    : View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        return slot;
    }

    private View relatedAvatar(IdentityData.Profile related, int size) {
        FrameLayout rear = new FrameLayout(context);
        GradientDrawable border = widgets.panel(blend(palette.glass, palette.accent, .16f), size);
        border.setStroke(widgets.dp(1), blend(palette.glass, palette.accent, .27f));
        rear.setBackground(border);
        if (related != null) {
            int face = size - 6;
            rear.addView(IdentityMark.avatar(context, session.presentation(related).withGifts("", ""),
                    widgets::artwork, face), new FrameLayout.LayoutParams(widgets.dp(face), widgets.dp(face), Gravity.CENTER));
        } else {
            ImageView silhouette = new ImageView(context);
            silhouette.setImageResource(R.drawable.space_ui_user);
            silhouette.setColorFilter(blend(palette.glass, palette.accent, .77f));
            rear.addView(silhouette, new FrameLayout.LayoutParams(widgets.dp(25), widgets.dp(25), Gravity.CENTER));
        }
        rear.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        return rear;
    }

    private FrameLayout.LayoutParams at(int width, int height, int left, int top) {
        FrameLayout.LayoutParams position = new FrameLayout.LayoutParams(width, height, Gravity.TOP | Gravity.LEFT);
        position.leftMargin = left;
        position.topMargin = top;
        return position;
    }

    private IdentityData.Profile relatedProfile(IdentityData.Profile profile, boolean owner, boolean preview) {
        if (!profile.owned) {
            return null;
        }
        if (profile.subprofile) {
            IdentityData.Profile main = data.profile("personal");
            return owner || guestPairAllowed(profile, main) ? main : null;
        }
        if (preview && session.pairedPreviewId != null) {
            IdentityData.Profile paired = session.profile(data, session.pairedPreviewId);
            if (paired.subprofile && guestPairAllowed(paired, profile)) {
                return paired;
            }
        }
        return null;
    }

    private boolean guestPairAllowed(IdentityData.Profile subprofile, IdentityData.Profile main) {
        IdentityData.Privacy subPrivacy = session.privacy(subprofile);
        return subPrivacy.mainLink && subPrivacy.permits(null) && session.privacy(main).permits(null);
    }

    private static IdentityData.Gift placedGift(List<IdentityData.Gift> gifts, String id) {
        for (IdentityData.Gift gift : gifts) {
            if (gift.id.equals(id)) {
                return gift;
            }
        }
        return null;
    }

    private Runnable giftAction(IdentityData.Profile profile, IdentityData.Gift gift) {
        return gift == null ? null : () -> host.open(ProfileGiftFlow.detailRoute(profile.id, gift.id));
    }

    private View shortcuts(IdentityData.Profile profile, boolean owner, IdentityData.Privacy privacy,
                           Section selected) {
        LinearLayout row = widgets.horizontal();
        if (owner || privacy.spaces) {
            shortcut(row, "layers", R.string.identity_profile_spaces, selected == Section.SPACES,
                    () -> select(profile, Section.SPACES));
        }
        if (owner) {
            shortcut(row, "bookmark", R.string.identity_profile_saved, false, () -> host.open("saved"));
        }
        shortcut(row, "image", R.string.identity_profile_media, selected == Section.MEDIA,
                () -> select(profile, Section.MEDIA));
        if (owner) {
            shortcut(row, "bot", R.string.identity_profile_assistant, selected == Section.ASSISTANT,
                    () -> select(profile, Section.ASSISTANT));
        }
        return row;
    }

    private void shortcut(LinearLayout row, String glyph, int label, boolean selected, Runnable action) {
        LinearLayout item = widgets.column();
        item.setGravity(Gravity.CENTER);
        item.setPadding(widgets.dp(2), widgets.dp(9), widgets.dp(2), widgets.dp(9));
        item.setMinimumHeight(widgets.dp(58));
        item.setBackground(widgets.clickable(selected ? 0xff243942 : palette.glass, 15));
        item.addView(widgets.icon(glyph, palette.accent), widgets.square(21));
        item.addView(widgets.center(widgets.label(label), 10, PRIMARY), widgets.spaced(4, 0));
        item.setOnClickListener(view -> action.run());
        item.setSelected(selected);
        item.setContentDescription(widgets.label(label));
        LinearLayout.LayoutParams sizing = new LinearLayout.LayoutParams(0, -1, 1);
        if (row.getChildCount() != 0) {
            sizing.setMarginStart(widgets.dp(6));
        }
        row.addView(item, sizing);
    }

    private View tabs(IdentityData.Profile profile, Section selected) {
        LinearLayout row = widgets.horizontal();
        row.setPadding(widgets.dp(5), widgets.dp(4), widgets.dp(5), widgets.dp(4));
        row.setBackground(widgets.panel(palette.glass, 26));
        Section[] sections = {Section.WALL, Section.ABOUT, Section.CAREER};
        int[] labels = {R.string.identity_profile_wall, R.string.identity_profile_about, R.string.identity_profile_career};
        for (int index = 0; index < sections.length; index++) {
            Section tab = sections[index];
            Button button = widgets.button(labels[index], false, () -> select(profile, tab));
            button.setTextColor(tab == selected ? palette.accent : SECONDARY);
            button.setTextSize(12);
            button.setSelected(tab == selected);
            row.addView(button, new LinearLayout.LayoutParams(0, widgets.dp(44), 1));
        }
        return row;
    }

    private View section(IdentityData.Profile profile, boolean owner, IdentityData.Privacy privacy, Section selected) {
        LinearLayout content = widgets.column();
        if (profile.subprofile) {
            if (owner || privacy.spaces) {
                addSpaces(content, profile, owner);
            }
            ProfileSession.Fields fields = session.fields(profile);
            if (!fields.about.isEmpty() && !fields.about.equals(fields.bio)) {
                content.addView(widgets.card(R.string.identity_profile_about, fields.about), widgets.spaced(8, 0));
            }
            return content;
        }
        switch (selected) {
            case ASSISTANT:
                addAssistantSection(content);
                break;
            case ABOUT:
                addAbout(content, profile);
                break;
            case CAREER:
                new ProfileCareerFlow(context, data, session, host, widgets, this::share)
                        .addTo(content, profile, owner, privacy);
                break;
            case SPACES:
                addSpaces(content, profile, owner);
                break;
            case MEDIA:
                for (IdentityData.Post post : data.posts(profile, owner)) {
                    if (!post.image.isEmpty()) {
                        addPostImage(content, post);
                    }
                }
                if (content.getChildCount() == 0) {
                    content.addView(widgets.text(widgets.label(R.string.identity_profile_no_media), 14, SECONDARY, false), widgets.full());
                }
                break;
            case WALL:
                if (profile.owned && !owner && !privacy.wall) {
                    content.addView(widgets.card(R.string.identity_profile_private_wall,
                            widgets.label(R.string.identity_profile_private_wall_description)), widgets.full());
                    break;
                }
                if (owner) {
                    content.addView(wallComposer(profile), widgets.spaced(3, 8));
                }
                if (owner || privacy.gifts) {
                    content.addView(giftShowcase(profile), widgets.spaced(6, 0));
                }
                boolean hasPosts = false;
                for (String postId : host.authoredWallPosts(profile.id, owner)) {
                    View publication = host.publicationCard(postId);
                    if (publication != null) {
                        content.addView(publication, widgets.spaced(8, 0));
                        hasPosts = true;
                    }
                }
                for (ProfileSession.WallNote note : session.wallNotes(profile.id)) {
                    LinearLayout post = wallCard();
                    post.addView(listRow(session.presentation(profile), widgets.label(R.string.identity_profile_just_now),
                            () -> inspectWallNote(profile, note), false), widgets.full());
                    post.addView(wallNoteText(note), widgets.spaced(6, 0));
                    content.addView(post, widgets.spaced(8, 0));
                    hasPosts = true;
                }
                for (IdentityData.Post post : data.posts(profile, owner)) {
                    content.addView(postPreview(profile, post), widgets.spaced(10, 0));
                    hasPosts = true;
                }
                if (!hasPosts) {
                    content.addView(widgets.text(widgets.label(R.string.identity_profile_no_posts), 14, SECONDARY, false), widgets.spaced(8, 0));
                }
                break;
        }
        return content;
    }

    private View wallComposer(IdentityData.Profile profile) {
        LinearLayout composer = widgets.horizontal();
        composer.setPadding(widgets.dp(10), widgets.dp(6), widgets.dp(12), widgets.dp(6));
        composer.setMinimumHeight(widgets.dp(46));
        composer.setBackground(widgets.clickable(palette.glass, 15));
        composer.addView(IdentityMark.avatar(context, session.presentation(profile).withGifts("", ""),
                widgets::artwork, 28), widgets.square(28));
        TextView prompt = widgets.text(widgets.label(R.string.identity_profile_new_post), 13, SECONDARY, false);
        prompt.setPadding(widgets.dp(8), 0, widgets.dp(8), 0);
        composer.addView(prompt, new LinearLayout.LayoutParams(0, -2, 1));
        composer.addView(widgets.icon("image", SECONDARY), widgets.square(21));
        composer.setOnClickListener(view -> composeWallNote(session.beginWallNote(profile.id)));
        return composer;
    }

    private void composeWallNote(ProfileSession.WallDraft draft) {
        if (wallDialog != null && wallDialog.isShowing()) {
            return;
        }
        LinearLayout fields = widgets.column();
        EditText title = widgets.field(fields, R.string.identity_profile_post_title, draft.title, 120, false);
        title.setSingleLine(true);
        EditText input = widgets.field(fields, R.string.identity_profile_post_text, draft.text, 1500, true);
        input.setMinLines(3);
        widgets.watchField(title, value -> draft.title = value);
        widgets.watchField(input, value -> draft.text = value);

        fields.addView(widgets.text(widgets.label(R.string.identity_profile_post_style), 13, SECONDARY, false), widgets.spaced(9, 5));
        RadioGroup styles = new RadioGroup(context);
        styles.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton recording = wallStyleChoice(R.string.identity_profile_post_standard);
        RadioButton quote = wallStyleChoice(R.string.identity_profile_post_quote);
        styles.addView(recording, new RadioGroup.LayoutParams(0, -2, 1f));
        RadioGroup.LayoutParams quoteSize = new RadioGroup.LayoutParams(0, -2, 1f);
        quoteSize.setMarginStart(widgets.dp(7));
        styles.addView(quote, quoteSize);
        styles.check(draft.presentation == ProfileSession.WallPresentation.QUOTE ? quote.getId() : recording.getId());
        styles.setOnCheckedChangeListener((group, checked) -> draft.presentation = checked == quote.getId()
                ? ProfileSession.WallPresentation.QUOTE : ProfileSession.WallPresentation.STANDARD);
        fields.addView(styles, widgets.full());

        AlertDialog dialog = new AlertDialog.Builder(context).setTitle(R.string.identity_profile_post_editor)
                .setView(widgets.dialogBody(fields)).setNegativeButton(R.string.identity_profile_cancel,
                        (window, button) -> session.discardWallNote(draft))
                .setPositiveButton(R.string.identity_profile_publish_local, null).create();
        wallDialog = dialog;
        dialog.setOnCancelListener(ignored -> session.discardWallNote(draft));
        dialog.setOnDismissListener(ignored -> {
            if (wallDialog == dialog) {
                wallDialog = null;
            }
        });
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            if (session.publishWallNote(draft)) {
                dialog.dismiss();
                host.render();
            } else if (draft.text.trim().isEmpty()) {
                input.setError(widgets.label(R.string.identity_profile_post_required));
                input.requestFocus();
            }
        }));
        dialog.show();
    }

    private RadioButton wallStyleChoice(int caption) {
        RadioButton choice = new RadioButton(context);
        choice.setId(View.generateViewId());
        choice.setText(caption);
        choice.setTextSize(12);
        choice.setGravity(Gravity.CENTER);
        choice.setPadding(widgets.dp(8), widgets.dp(8), widgets.dp(8), widgets.dp(8));
        choice.setMinHeight(widgets.dp(43));
        choice.setButtonDrawable((Drawable) null);
        int[] selected = {android.R.attr.state_checked};
        int[] normal = new int[0];
        choice.setTextColor(new ColorStateList(new int[][]{selected, normal}, new int[]{palette.accent, SECONDARY}));
        GradientDrawable active = widgets.panel(0xff24363d, 10);
        active.setStroke(widgets.dp(1), 0xff446773);
        GradientDrawable idle = widgets.panel(palette.glass, 10);
        idle.setStroke(widgets.dp(1), 0xff303a3e);
        StateListDrawable background = new StateListDrawable();
        background.addState(selected, active);
        background.addState(normal, idle);
        choice.setBackground(new RippleDrawable(ColorStateList.valueOf(0x2599d6e8), background, null));
        return choice;
    }

    private View wallNoteText(ProfileSession.WallNote note) {
        boolean quote = note.presentation == ProfileSession.WallPresentation.QUOTE;
        String title = note.title.trim();
        String body = note.text.trim();
        if (title.equals(body)) {
            body = "";
        } else if (!title.isEmpty()) {
            String[] lines = body.split("\\R", 2);
            if (lines.length == 2 && title.equals(lines[0].trim())) {
                body = lines[1].trim();
            }
        }
        if (quote && title.isEmpty()) {
            title = body;
            body = "";
        }
        Typeface quoteTypeface = quote ? context.getResources().getFont(R.font.wall_quote_caveat) : null;
        return PublicationCard.copy(context, title, widgets.label(quote ? R.string.compose_quote : R.string.compose_record),
                body, PRIMARY, SECONDARY, quoteTypeface, 0);
    }

    private void inspectWallNote(IdentityData.Profile profile, ProfileSession.WallNote note) {
        LinearLayout content = widgets.column();
        content.addView(wallNoteText(note), widgets.full());
        new AlertDialog.Builder(context).setTitle(session.fields(profile).name).setView(widgets.dialogBody(content))
                .setPositiveButton(R.string.identity_profile_done, null).show();
    }

    private View giftShowcase(IdentityData.Profile profile) {
        GiftShowcaseView showcase = new GiftShowcaseView(context);
        showcase.setHeading(widgets.label(R.string.identity_profile_gifts));
        showcase.setTheme(new ShowcaseTheme(palette.glass, PRIMARY, SECONDARY, 0x20ffffff, Color.TRANSPARENT));
        showcase.setCompact(true);
        List<GiftItem> items = new ArrayList<>();
        Map<String, String> images = new LinkedHashMap<>();
        for (IdentityData.Gift gift : session.gifts(data, profile)) {
            if (session.onShowcase(gift)) {
                items.add(new GiftItem(gift.id, gift.title, gift.author));
                images.put(gift.id, gift.artwork);
            }
        }
        showcase.setArtworkProvider((image, gift) -> image.setImageDrawable(widgets.artwork(images.get(gift.getId()))));
        showcase.setGifts(items);
        showcase.setListener(new GiftShowcaseView.Listener() {
            @Override public void onGiftClick(String giftId) {
                host.open(ProfileGiftFlow.detailRoute(profile.id, giftId));
            }

            @Override public void onViewAll() {
                host.open("profile-gifts:" + profile.id);
            }
        });
        showcase.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) {
                showcase.setScrollOffset(session.giftScroll.getOrDefault(profile.id, 0));
            }

            @Override public void onViewDetachedFromWindow(View view) {
                session.giftScroll.put(profile.id, showcase.getScrollOffset());
            }
        });
        return showcase;
    }

    private void addAbout(LinearLayout content, IdentityData.Profile profile) {
        ProfileSession.Fields fields = session.fields(profile);
        if (!fields.about.isEmpty()) {
            content.addView(widgets.card(R.string.identity_profile_about, fields.about), widgets.full());
        }
        if (!fields.city.isEmpty()) {
            content.addView(widgets.card(R.string.identity_profile_city, fields.city), widgets.spaced(8, 0));
        }
        if (!fields.occupation.isEmpty()) {
            content.addView(widgets.card(R.string.identity_profile_occupation, fields.occupation), widgets.spaced(8, 0));
        }
        if (!fields.website.isEmpty()) {
            LinearLayout link = widgets.card(R.string.identity_profile_website, fields.website);
            link.setBackground(widgets.clickable(palette.surface, 16));
            link.setOnClickListener(view -> copy(widgets.label(R.string.identity_profile_website), fields.website));
            content.addView(link, widgets.spaced(8, 0));
        }
        if (!fields.interests.isEmpty()) {
            LinearLayout interests = widgets.card(R.string.identity_profile_interests, "");
            widgets.addProfileChips(interests, fields.interests);
            content.addView(interests, widgets.spaced(8, 0));
        }
    }

    private void addSpaces(LinearLayout content, IdentityData.Profile profile, boolean owner) {
        List<IdentityData.Space> spaces = data.spaces(profile, owner);
        if (spaces.isEmpty()) {
            if (!profile.subprofile) {
                content.addView(widgets.text(widgets.label(R.string.identity_profile_no_spaces), 14, SECONDARY, false), widgets.full());
            }
            return;
        }
        content.addView(widgets.text(widgets.label(R.string.identity_profile_spaces), 19, PRIMARY, true), widgets.spaced(3, 7));
        for (IdentityData.Space space : spaces) {
            LinearLayout row = listRow(new IdentityPresentation(space.title, space.image, "", "", "", space.tint),
                    space.description, () -> host.open("space:" + space.id), false);
            content.addView(row, widgets.spaced(6, 0));
        }
    }

    private View postPreview(IdentityData.Profile profile, IdentityData.Post post) {
        View shared = host.publicationCard(post.id);
        if (shared != null) {
            return shared;
        }
        LinearLayout card = wallCard();
        card.addView(listRow(session.presentation(profile), post.time, () -> host.open("post:" + post.id), false), widgets.full());
        View copy = PublicationCard.copy(context, "", widgets.label(R.string.compose_record), post.text,
                PRIMARY, SECONDARY, null, 0);
        copy.setOnClickListener(view -> host.open("post:" + post.id));
        card.addView(copy, widgets.spaced(8, 6));
        addPostImage(card, post);
        View actions = host.publicationActions(post.id);
        if (actions != null) {
            card.addView(actions, widgets.full());
        }
        return card;
    }

    private LinearLayout wallCard() {
        LinearLayout card = widgets.card(0, "");
        card.setBackground(PublicationCard.wallSurface(context, palette.surface));
        card.setClipToOutline(true);
        return card;
    }

    private void addPostImage(LinearLayout target, IdentityData.Post post) {
        Drawable drawing = widgets.artwork(post.image);
        if (drawing == null) {
            return;
        }
        ImageView image = new ImageView(context);
        image.setImageDrawable(drawing);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setBackground(widgets.panel(palette.surface, 10));
        image.setClipToOutline(true);
        image.setContentDescription(widgets.label(R.string.identity_profile_open_post));
        image.setOnClickListener(view -> host.open("post:" + post.id));
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-1, widgets.dp(150));
        position.topMargin = widgets.dp(6);
        target.addView(image, position);
    }

    private void select(IdentityData.Profile profile, Section section) {
        session.sections.put(profile.id, section);
        host.render();
    }

    private void choose(View anchor) {
        List<IdentityData.Profile> profiles = session.ownedProfiles(data);
        int create = profiles.size();
        String[] labels = new String[create + 1];
        String[] details = new String[labels.length];
        int selected = -1;
        for (int index = 0; index < create; index++) {
            IdentityData.Profile profile = profiles.get(index);
            labels[index] = session.fields(profile).name;
            details[index] = session.fields(profile).occupation;
            if (profile.id.equals(session.selectedId)) {
                selected = index;
            }
        }
        labels[create] = SubprofileEditor.label(context, "create_title");
        ConceptPopup.chooseWithArtwork(context, anchor, widgets.label(R.string.identity_profile_choose), labels, details,
                index -> index == create ? widgets.icon("plus", palette.accent)
                        : profileChoiceMark(profiles.get(index)),
                selected, index -> {
                    if (index == create) {
                        session.startSubprofileDraft(data, null);
                    } else {
                        session.closePreview();
                        String profileId = profiles.get(index).id;
                        session.select(profileId);
                        host.onOwnedProfileSelected(profileId);
                    }
                    host.render();
                });
    }

    private View profileChoiceMark(IdentityData.Profile profile) {
        IdentityPresentation identity = session.presentation(profile).withGifts("", "");
        if (!profile.subprofile) {
            return IdentityMark.avatar(context, identity, widgets::artwork, 28);
        }
        FrameLayout ring = new FrameLayout(context);
        int base = blend(BACKGROUND, identity.tint, .45f);
        ring.setBackground(widgets.panel(GradientDrawable.Orientation.TL_BR, new int[]{identity.tint, base}, 16));
        ring.addView(IdentityMark.avatar(context, identity, widgets::artwork, 24),
                new FrameLayout.LayoutParams(widgets.dp(24), widgets.dp(24), Gravity.CENTER));
        return ring;
    }

    private void menu(IdentityData.Profile profile, View anchor, boolean fromSettings) {
        List<String> names = new ArrayList<>();
        names.add(widgets.label(R.string.identity_profile_privacy));
        names.add(widgets.label(R.string.identity_profile_guest_view));
        names.add(widgets.label(R.string.identity_profile_share));
        if (profile.owned && profile.subprofile && !profile.id.equals(session.previewId)) {
            names.add(SubprofileEditor.label(context, "delete"));
        }
        int[] icons = {R.drawable.space_ui_sliders, R.drawable.space_ui_user, R.drawable.identity_ic_share,
                dev.enodia.spaces.ui.R.drawable.concept_popup_close};
        ConceptPopup.choose(context, anchor, widgets.label(R.string.identity_profile_menu), names.toArray(new String[0]),
                icons, null, -1, index -> {
                    switch (index) {
                        case 0:
                            privacy().show(profile);
                            break;
                        case 1:
                            session.preview(profile.id);
                            if (fromSettings) {
                                host.open("profile:self");
                            } else {
                                host.render();
                            }
                            break;
                        case 2:
                            share(profile);
                            break;
                        case 3:
                            confirmSubprofileRemoval(profile);
                            break;
                    }
                });
    }

    private void confirmSubprofileRemoval(IdentityData.Profile profile) {
        new AlertDialog.Builder(context)
                .setTitle(SubprofileEditor.label(context, "delete_title"))
                .setMessage(SubprofileEditor.label(context, "delete_description"))
                .setNegativeButton(R.string.identity_profile_cancel, null)
                .setPositiveButton(SubprofileEditor.label(context, "delete_confirm"), (dialog, button) -> {
                    if (session.removeSubprofile(profile)) {
                        host.render();
                    }
                }).show();
    }

    private void edit(IdentityData.Profile profile) {
        if (profile.subprofile) {
            session.startSubprofileDraft(data, profile);
            host.render();
            return;
        }
        session.mainProfileDraft = new ProfileSession.MainProfileDraft(session.fields(profile));
        host.render();
    }

    private void share(IdentityData.Profile profile) {
        int title = profile.subprofile ? R.string.identity_profile_share_subprofile : R.string.identity_profile_share_main;
        DemoSharePreview.create(context, title, null).show();
    }

    private void copy(String title, String value) {
        ClipboardManager clipboard = context.getSystemService(ClipboardManager.class);
        if (clipboard != null && !value.isEmpty()) {
            clipboard.setPrimaryClip(ClipData.newPlainText(title, value));
            Toast.makeText(context, R.string.identity_profile_copied, Toast.LENGTH_SHORT).show();
        }
    }

    private void offlineCall(int title) {
        new AlertDialog.Builder(context).setTitle(title)
                .setMessage(R.string.identity_profile_offline_call).setPositiveButton(R.string.identity_profile_done, null).show();
    }

    private void exitPreview() {
        session.closePreview();
        host.render();
    }

    private void addAssistantSection(LinearLayout content) {
        AssistantSummary assistant = host.personalAssistantSummary(context);
        LinearLayout row = widgets.horizontal();
        row.setMinimumHeight(widgets.dp(60));
        row.setPadding(widgets.dp(10), widgets.dp(8), widgets.dp(10), widgets.dp(8));
        row.setBackground(widgets.clickable(palette.surface, 13));
        row.setContentDescription(widgets.label(R.string.identity_profile_assistant_summary, assistant.name, assistant.status));
        row.setFocusable(true);
        row.setOnClickListener(view -> host.open("assistant:personal"));

        ImageView mark = new ImageView(context);
        mark.setBackground(widgets.panel(0xff273c43, 11));
        mark.setClipToOutline(true);
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        Drawable logo = widgets.artwork(assistant.artwork);
        if (logo == null) {
            mark.setPadding(widgets.dp(8), widgets.dp(8), widgets.dp(8), widgets.dp(8));
            mark.setImageDrawable(widgets.glyph("edit".equals(assistant.artwork) ? "edit" : "bot", palette.accent));
            mark.setScaleType(ImageView.ScaleType.FIT_CENTER);
        } else {
            mark.setImageDrawable(logo);
            mark.setScaleType(ImageView.ScaleType.CENTER_CROP);
        }
        row.addView(mark, widgets.square(38));

        LinearLayout labels = widgets.column();
        labels.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        labels.addView(widgets.text(assistant.name, 15, PRIMARY, true), widgets.full());
        labels.addView(widgets.text(assistant.status, 12, SECONDARY, false), widgets.spaced(2, 0));
        LinearLayout.LayoutParams textPosition = new LinearLayout.LayoutParams(0, -2, 1);
        textPosition.setMarginStart(widgets.dp(10));
        row.addView(labels, textPosition);
        row.addView(widgets.icon("arrow", SECONDARY), widgets.square(17));
        content.addView(row, widgets.full());

        content.addView(assistantAction(R.string.identity_profile_choose_assistant,
                dev.enodia.spaces.ui.R.drawable.dashboard_icon_sparkle, host::choosePersonalAssistant), widgets.spaced(8, 0));
        content.addView(assistantAction(R.string.reply_bots_open,
                dev.enodia.spaces.ui.R.drawable.dashboard_icon_sliders, () -> host.open("reply-bots")), widgets.spaced(8, 0));
    }

    private Button assistantAction(int title, int drawable, Runnable action) {
        Button result = widgets.button(title, false, action);
        result.setTextColor(PRIMARY);
        result.setBackground(widgets.clickable(0xff23272a, 12));
        Drawable mark = context.getDrawable(drawable).mutate();
        mark.setTint(SECONDARY);
        mark.setBounds(0, 0, widgets.dp(16), widgets.dp(16));
        result.setCompoundDrawablesRelative(mark, null, null, null);
        result.setCompoundDrawablePadding(widgets.dp(6));
        return result;
    }

    private LinearLayout listRow(IdentityPresentation person, String description, Runnable onClick, boolean chosen) {
        LinearLayout row = widgets.horizontal();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(widgets.dp(60));
        row.setPadding(widgets.dp(9), widgets.dp(7), widgets.dp(9), widgets.dp(7));
        int surface = palette.tinted ? PROFILE_GLASS : palette.surface;
        row.setBackground(widgets.clickable(chosen ? 0xff25404a : surface, 12));
        row.addView(IdentityMark.avatar(context, person, widgets::artwork, 42), widgets.square(42));
        LinearLayout labels = widgets.column();
        labels.addView(IdentityMark.name(context, person, widgets::artwork, 15, PRIMARY, false), widgets.fit());
        if (!description.isEmpty()) {
            labels.addView(widgets.text(description, 13, SECONDARY, false), widgets.spaced(3, 0));
        }
        LinearLayout.LayoutParams textPosition = new LinearLayout.LayoutParams(0, -2, 1);
        textPosition.setMarginStart(widgets.dp(10));
        row.addView(labels, textPosition);
        row.addView(widgets.icon(chosen ? "check" : "arrow", chosen ? palette.accent : SECONDARY), widgets.square(19));
        row.setSelected(chosen);
        row.setOnClickListener(view -> onClick.run());
        return row;
    }

    private void addAction(LinearLayout parent, String glyph, int label, Runnable action) {
        LinearLayout.LayoutParams position = widgets.square(46);
        position.setMarginStart(widgets.dp(7));
        ImageButton button = widgets.iconButton(glyph, label, action);
        button.setBackground(widgets.clickable(PROFILE_GLASS, 14));
        parent.addView(button, position);
    }

}

package dev.enodia.spaces.demo;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import dev.enodia.spaces.ui.identity.IdentityMark;
import dev.enodia.spaces.ui.menu.ConceptPopup;
import dev.enodia.spaces.ui.identity.IdentityPresentation;

/** Offline editor for the three subprofile fields and their local appearance. */
final class SubprofileEditor {
    static final class Draft {
        final String profileId;
        String name;
        String occupation;
        String status;
        String photo;
        int tint;

        Draft(String profileId, String name, String occupation, String status, String photo, int tint) {
            this.profileId = profileId;
            this.name = name;
            this.occupation = occupation;
            this.status = status;
            this.photo = photo;
            this.tint = tint;
        }

        boolean creating() {
            return profileId.isEmpty();
        }
    }

    static final int DEFAULT_TINT = 0xffb69af2;
    private static final int BACKGROUND = 0xff141619;
    private static final int PANEL = 0xff20242a;
    private static final int PRIMARY = 0xfff1f4f6;
    private static final int SECONDARY = 0xffa9b3bc;
    private static final int ACCENT = 0xffa2cee8;
    private static final int[] COLORS = {
        0xff8dbde5, 0xffd69cc5, 0xffb69af2, 0xff87c9ae, 0xffe4ad85, 0xff6f9ce5
    };
    private static final String[] COLOR_NAMES = {"ice", "rose", "violet", "green", "peach", "blue"};
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private final Context context;
    private final IdentityData data;
    private final ProfileSession session;
    private final ProfileFlow.Host host;
    private final Draft draft;
    private FrameLayout avatar;
    private LinearLayout swatches;

    SubprofileEditor(Context context, IdentityData data, ProfileSession session, ProfileFlow.Host host) {
        this.context = context;
        this.data = data;
        this.session = session;
        this.host = host;
        this.draft = session.subprofileDraft;
    }

    View view() {
        LinearLayout root = column();
        root.setBackgroundColor(BACKGROUND);
        root.setFocusableInTouchMode(true);
        LinearLayout toolbar = row();
        pad(toolbar, 6, 4, 12, 4);
        toolbar.addView(button("‹", label("back"), this::close), size(46, 48));
        toolbar.addView(text(label(draft.creating() ? "create_title" : "edit_title"), 19, PRIMARY, true),
                stretch());
        root.addView(toolbar, full());

        ScrollView scroll = new ScrollView(context);
        LinearLayout body = column();
        pad(body, 16, 9, 16, 20);
        scroll.addView(body, new ScrollView.LayoutParams(MATCH, WRAP));
        root.addView(scroll, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        LinearLayout identity = row();
        pad(identity, 11, 10, 11, 10);
        identity.setBackground(panel(PANEL, 19));
        LinearLayout artwork = column();
        artwork.setGravity(Gravity.CENTER_HORIZONTAL);
        avatar = new FrameLayout(context);
        artwork.addView(avatar, size(72, 72));
        TextView choosePhoto = button(label("change_photo"), null, null);
        choosePhoto.setBackground(panel(BACKGROUND, 20));
        choosePhoto.setOnClickListener(this::pickArt);
        artwork.addView(choosePhoto, full());
        identity.addView(artwork, wrap());

        LinearLayout fields = column();
        pad(fields, 10, 0, 0, 0);
        EditText name = field(fields, "name", draft.name, 60, false, value -> {
            draft.name = value;
            preview();
        });
        field(fields, "occupation", draft.occupation, 500, false, value -> draft.occupation = value);
        identity.addView(fields, stretch());
        body.addView(identity, full());
        preview();
        field(body, "status", draft.status, 180, true, value -> draft.status = value);
        body.addView(title("colors"), margin(13, 5));
        HorizontalScrollView colorBar = new HorizontalScrollView(context);
        colorBar.setHorizontalScrollBarEnabled(false);
        swatches = row();
        colorBar.addView(swatches, new HorizontalScrollView.LayoutParams(WRAP, WRAP));
        body.addView(colorBar, full());
        updateSwatches();
        if (!draft.creating()) {
            addMemberships(body);
        }

        TextView save = button(label(draft.creating() ? "create" : "save"), null, () -> {
            if (draft.name.trim().isEmpty()) {
                name.setError(label("name_required"));
                name.requestFocus();
                return;
            }
            boolean created = draft.creating();
            session.saveSubprofile(data);
            Toast.makeText(context, label(created ? "created" : "saved"), Toast.LENGTH_SHORT).show();
            if (created) {
                host.open("profile:self");
            } else {
                host.render();
            }
        });
        save.setTextColor(0xff15242b);
        save.setBackground(panel(ACCENT, 24));
        LinearLayout.LayoutParams submit = margin(10, 10);
        submit.setMarginStart(dp(16));
        submit.setMarginEnd(dp(16));
        root.addView(save, submit);
        root.requestFocus();
        return root;
    }

    private void close() {
        if (session.cancelSubprofileDraft()) {
            host.render();
        }
    }

    private void addMemberships(LinearLayout body) {
        IdentityData.Profile profile = session.profile(data, draft.profileId);
        body.addView(title("spaces"), margin(12, 4));
        for (IdentityData.Space space : data.spaces(profile, true)) {
            TextView entry = button(space.title, null, () -> host.open("space:" + space.id));
            entry.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            body.addView(entry, full());
        }
        if (profile.spaceIds.isEmpty()) {
            body.addView(text(label("no_spaces"), 14, SECONDARY, false), full());
        }
    }

    private void pickArt(View anchor) {
        Map<String, String> options = new LinkedHashMap<>();
        options.put("", label("initial"));
        for (IdentityData.Profile profile : data.ownedProfiles()) {
            IdentityPresentation identity = session.presentation(profile);
            if (!identity.photo.isEmpty() && !options.containsKey(identity.photo)) {
                options.put(identity.photo, identity.name + " · " + profile.identityLabel);
            }
        }
        if (!draft.photo.isEmpty()) {
            options.putIfAbsent(draft.photo, label("current_photo"));
        }
        String[] keys = options.keySet().toArray(new String[0]);
        String[] captions = options.values().toArray(new String[0]);
        int selected = 0;
        for (int index = 1; index < keys.length; index++) {
            if (keys[index].equals(draft.photo)) {
                selected = index;
                break;
            }
        }
        ConceptPopup.chooseWithArtwork(context, anchor, label("change_photo"), captions, null, index -> {
            IdentityPresentation choice = new IdentityPresentation(draft.name.trim(), keys[index],
                    "", "", "", draft.tint);
            return IdentityMark.avatar(context, choice, key -> IdentityData.drawable(context, key), 28);
        }, selected, position -> {
            draft.photo = keys[position];
            preview();
        });
    }

    private void preview() {
        avatar.removeAllViews();
        IdentityPresentation identity = new IdentityPresentation(draft.name.trim(), draft.photo,
                "", "", "", draft.tint);
        View art = IdentityMark.avatar(context, identity, key -> IdentityData.drawable(context, key), 66);
        art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams layout = new FrameLayout.LayoutParams(dp(66), dp(66), Gravity.CENTER);
        avatar.addView(art, layout);
        avatar.setBackground(gradient(draft.tint));
    }

    private void updateSwatches() {
        swatches.removeAllViews();
        boolean found = false;
        for (int index = 0; index < COLORS.length; index++) {
            swatch(COLORS[index], label(COLOR_NAMES[index]));
            found |= COLORS[index] == draft.tint;
        }
        if (!found) {
            swatch(draft.tint, label("current_color"));
        }
    }

    private void swatch(int tint, String description) {
        boolean selected = draft.tint == tint;
        TextView item = button(selected ? "✓" : "", description, () -> {
            draft.tint = tint;
            preview();
            updateSwatches();
        });
        item.setSelected(selected);
        item.setTextColor(0xff14252d);
        GradientDrawable fill = panel(tint, 21);
        if (selected) {
            fill.setStroke(dp(2), PRIMARY);
        }
        item.setBackground(fill);
        LinearLayout.LayoutParams layout = size(42, 42);
        layout.setMarginEnd(dp(7));
        swatches.addView(item, layout);
    }

    private EditText field(LinearLayout wrap, String key, String current, int limit, boolean multiLine,
                           Consumer<String> changed) {
        wrap.addView(title(key), margin(9, 3));
        EditText input = new EditText(context);
        input.setTextColor(PRIMARY);
        input.setHintTextColor(SECONDARY);
        input.setTextSize(15);
        input.setContentDescription(label(key));
        input.setHint(label(key));
        int type = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;
        input.setInputType(multiLine ? type | InputType.TYPE_TEXT_FLAG_MULTI_LINE : type);
        input.setSingleLine(!multiLine);
        input.setMinLines(multiLine ? 2 : 1);
        input.setMaxLines(multiLine ? 4 : 1);
        input.setMinHeight(dp(44));
        input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(limit)});
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        input.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        input.setBackground(panel(0xff15181c, 11));
        pad(input, 10, 7, 10, 7);
        input.setText(current);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                changed.accept(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        wrap.addView(input, full());
        return input;
    }

    private TextView title(String key) {
        TextView heading = text(label(key), 14, PRIMARY, true);
        if (Build.VERSION.SDK_INT >= 28) {
            heading.setAccessibilityHeading(true);
        }
        return heading;
    }

    private TextView button(String caption, String description, Runnable action) {
        TextView button = text(caption, 14, ACCENT, true);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(44));
        pad(button, 9, 5, 9, 5);
        if (description != null) {
            button.setContentDescription(description);
        }
        button.setFocusable(true);
        if (action != null) {
            button.setOnClickListener(view -> action.run());
        }
        button.setForeground(new RippleDrawable(ColorStateList.valueOf(0x259ecced), null, panel(Color.WHITE, 13)));
        button.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View view, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(view, info);
                info.setClassName(android.widget.Button.class.getName());
            }
        });
        return button;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextColor(color);
        text.setTextSize(size);
        if (bold) {
            text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return text;
    }

    private GradientDrawable gradient(int tint) {
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff35405d, tint});
        background.setShape(GradientDrawable.OVAL);
        return background;
    }

    private GradientDrawable panel(int color, int radius) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(radius));
        return background;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private void pad(View view, int left, int top, int right, int bottom) {
        view.setPaddingRelative(dp(left), dp(top), dp(right), dp(bottom));
    }

    private int dp(int points) {
        return Math.round(points * context.getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams margin(int top, int bottom) {
        LinearLayout.LayoutParams size = full();
        size.topMargin = dp(top);
        size.bottomMargin = dp(bottom);
        return size;
    }

    private LinearLayout.LayoutParams size(int width, int height) {
        return new LinearLayout.LayoutParams(dp(width), dp(height));
    }

    private static LinearLayout.LayoutParams stretch() {
        return new LinearLayout.LayoutParams(0, WRAP, 1);
    }

    private static LinearLayout.LayoutParams full() {
        return new LinearLayout.LayoutParams(MATCH, WRAP);
    }

    private static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(WRAP, WRAP);
    }

    private String label(String key) {
        return label(context, key);
    }

    static String label(Context context, String key) {
        int id = DemoResources.string("subprofile_" + key);
        if (id == 0) {
            throw new IllegalArgumentException("Missing subprofile label " + key);
        }
        return context.getString(id);
    }
}

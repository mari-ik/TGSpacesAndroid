package dev.enodia.spaces.demo;

import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import dev.enodia.spaces.ui.identity.IdentityMark;
import dev.enodia.spaces.ui.identity.IdentityPresentation;
import dev.enodia.spaces.ui.menu.ConceptPopup;

import static dev.enodia.spaces.demo.ProfilePalette.BACKGROUND;
import static dev.enodia.spaces.demo.ProfilePalette.PRIMARY;
import static dev.enodia.spaces.demo.ProfilePalette.SECONDARY;

final class MainProfileEditor {
    private final Context context;
    private final IdentityData data;
    private final ProfileSession session;
    private final ProfileFlow.Host host;
    private final ProfileWidgets widgets;
    private final ProfilePalette palette;

    MainProfileEditor(Context context, IdentityData data, ProfileSession session, ProfileFlow.Host host,
                  ProfileWidgets widgets) {
        this.context = context;
        this.data = data;
        this.session = session;
        this.host = host;
        this.widgets = widgets;
        this.palette = widgets.palette;
    }

    View view() {
        ProfileSession.MainProfileDraft draft = session.mainProfileDraft;
        IdentityData.Profile personal = data.profile("personal");
        LinearLayout root = widgets.column();
        root.setBackgroundColor(BACKGROUND);
        root.setFocusableInTouchMode(true);
        LinearLayout bar = widgets.horizontal();
        bar.setPadding(widgets.dp(9), widgets.dp(4), widgets.dp(12), widgets.dp(4));
        bar.addView(widgets.iconButton("back", R.string.identity_profile_back, host::back), widgets.square(42));
        TextView heading = widgets.text(widgets.label(R.string.identity_settings_edit), 18, PRIMARY, true);
        heading.setPadding(widgets.dp(9), 0, 0, 0);
        bar.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(bar, widgets.full());

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout fields = widgets.column();
        fields.setPadding(widgets.dp(16), widgets.dp(3), widgets.dp(16), widgets.dp(26));
        scroll.addView(fields, new ScrollView.LayoutParams(-1, -2));
        EditText name = editorField(fields, R.string.identity_profile_name, draft.name, 60, false,
                value -> draft.name = value);
        editorField(fields, R.string.identity_profile_username, draft.username, 60, false,
                value -> draft.username = value);
        LinearLayout photo = widgets.horizontal();
        FrameLayout picture = new FrameLayout(context);
        photo.addView(picture, widgets.square(55));
        Runnable displayPhoto = () -> {
            picture.removeAllViews();
            IdentityPresentation preview = new IdentityPresentation(draft.name.trim(), draft.photo, "", "", "",
                    personal.presentation.tint);
            picture.addView(IdentityMark.avatar(context, preview, widgets::artwork, 55),
                    new FrameLayout.LayoutParams(-1, -1));
        };
        displayPhoto.run();
        widgets.watchField(name, ignored -> displayPhoto.run());
        Button choosePhoto = widgets.button(R.string.identity_profile_avatar, false, () -> {});
        choosePhoto.setTextColor(PRIMARY);
        choosePhoto.setBackground(widgets.clickable(palette.surface, 20));
        choosePhoto.setOnClickListener(anchor -> chooseMainPhoto(anchor, draft, displayPhoto));
        LinearLayout.LayoutParams photoButton = widgets.fit();
        photoButton.setMarginStart(widgets.dp(10));
        photo.addView(choosePhoto, photoButton);
        fields.addView(photo, widgets.spaced(12, 0));
        editorField(fields, R.string.identity_profile_short_description, draft.bio, 180, true, value -> draft.bio = value);
        editorField(fields, R.string.identity_profile_about, draft.about, 1500, true, value -> draft.about = value);
        editorField(fields, R.string.identity_profile_city, draft.city, 80, false, value -> draft.city = value);
        editorField(fields, R.string.identity_profile_occupation, draft.occupation, 500, false,
                value -> draft.occupation = value);
        editorField(fields, R.string.identity_profile_website, draft.website, 500, false,
                value -> draft.website = value);
        fields.addView(widgets.text(widgets.label(R.string.identity_profile_interests), 13, SECONDARY, true), widgets.spaced(14, 3));
        Set<String> options = new LinkedHashSet<>();
        Collections.addAll(options, context.getResources().getStringArray(R.array.identity_profile_interest_options));
        options.addAll(draft.interests);
        LinearLayout line = null;
        int index = 0;
        for (String interest : options) {
            if (index++ % 2 == 0) {
                line = widgets.horizontal();
                fields.addView(line, widgets.spaced(4, 0));
            }
            CheckBox choice = widgets.privacyCheck(interest, draft.interests.contains(interest));
            choice.setTextSize(12);
            choice.setMinHeight(widgets.dp(36));
            choice.setBackground(widgets.clickable(palette.surface, 18));
            choice.setOnCheckedChangeListener((view, checked) -> {
                if (checked) {
                    draft.interests.add(interest);
                } else {
                    draft.interests.remove(interest);
                }
            });
            LinearLayout.LayoutParams option = new LinearLayout.LayoutParams(0, -2, 1);
            option.setMarginEnd(widgets.dp(5));
            line.addView(choice, option);
        }
        Button save = widgets.button(R.string.identity_profile_save, true, () -> {
            if (draft.name.trim().isEmpty()) {
                name.setError(widgets.label(R.string.identity_profile_name_required));
                name.requestFocus();
                scroll.smoothScrollTo(0, 0);
                return;
            }
            session.edit(personal, draft.fields());
            session.cancelMainProfileDraft();
            host.render();
        });
        save.setBackground(widgets.primaryAction());
        save.setTextColor(Color.WHITE);
        save.setMinimumHeight(widgets.dp(46));
        fields.addView(save, widgets.spaced(16, 0));
        root.requestFocus();
        return root;
    }

    private EditText editorField(LinearLayout parent, int caption, String value, int limit, boolean multiline,
                                 Consumer<String> onEdit) {
        EditText input = widgets.styledProfileField(parent, caption, value, limit, multiline);
        widgets.watchField(input, onEdit);
        return input;
    }

    private void chooseMainPhoto(View anchor, ProfileSession.MainProfileDraft draft, Runnable refresh) {
        List<IdentityData.Profile> choices = data.ownedProfiles();
        String[] names = new String[choices.size()];
        int selected = -1;
        for (int index = 0; index < choices.size(); index++) {
            IdentityPresentation identity = choices.get(index).presentation;
            names[index] = identity.name;
            if (identity.photo.equals(draft.photo)) {
                selected = index;
            }
        }
        ConceptPopup.chooseWithArtwork(context, anchor, widgets.label(R.string.identity_profile_avatar), names, null,
                index -> IdentityMark.avatar(context, choices.get(index).presentation.withGifts("", ""), widgets::artwork, 28),
                selected, index -> {
                    draft.photo = choices.get(index).presentation.photo;
                    refresh.run();
                });
    }

}

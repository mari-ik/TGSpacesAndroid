package dev.enodia.spaces.demo;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.enodia.spaces.ui.identity.IdentityMark;
import dev.enodia.spaces.ui.identity.IdentityPresentation;

import static dev.enodia.spaces.demo.ProfilePalette.PRIMARY;
import static dev.enodia.spaces.demo.ProfilePalette.SECONDARY;

final class ProfilePrivacyFlow {
    private final Context context;
    private final IdentityData data;
    private final ProfileSession session;
    private final ProfileFlow.Host host;
    private final ProfileWidgets widgets;

    ProfilePrivacyFlow(Context context, IdentityData data, ProfileSession session, ProfileFlow.Host host,
                  ProfileWidgets widgets) {
        this.context = context;
        this.data = data;
        this.session = session;
        this.host = host;
        this.widgets = widgets;
    }

    void show(IdentityData.Profile profile) {
        IdentityData.Privacy current = session.privacy(profile);
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);
        LinearLayout content = widgets.column();
        content.setPadding(widgets.dp(16), widgets.dp(12), widgets.dp(16), widgets.dp(16));

        LinearLayout header = widgets.horizontal();
        TextView title = widgets.text(widgets.label(R.string.identity_profile_privacy), 17, PRIMARY, true);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        ImageButton close = new ImageButton(context);
        close.setImageResource(dev.enodia.spaces.ui.R.drawable.concept_popup_close);
        close.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        close.setImageTintList(ColorStateList.valueOf(SECONDARY));
        close.setBackground(widgets.clickable(Color.TRANSPARENT, 16));
        close.setContentDescription(widgets.label(R.string.close));
        close.setOnClickListener(view -> dialog.dismiss());
        header.addView(close, widgets.square(42));
        content.addView(header, widgets.full());
        content.addView(privacyIdentity(profile, widgets.label(profile.subprofile
                ? R.string.identity_profile_subprofile : R.string.identity_privacy_main_profile)), widgets.spaced(4, 12));

        int audienceTitle = profile.subprofile ? R.string.identity_privacy_subprofile_audience
                : R.string.identity_privacy_main_audience;
        content.addView(widgets.text(widgets.label(audienceTitle), 14, PRIMARY, true), widgets.spaced(4, 3));
        RadioGroup audience = new RadioGroup(context);
        IdentityData.Audience[] options = IdentityData.Audience.values();
        int[] labels = {R.string.identity_profile_everyone, R.string.identity_profile_my_contacts,
                R.string.identity_profile_nobody};
        for (int index = 0; index < options.length; index++) {
            RadioButton choice = new RadioButton(context);
            choice.setId(View.generateViewId());
            choice.setText(labels[index]);
            widgets.stylePrivacyToggle(choice);
            audience.addView(choice, new RadioGroup.LayoutParams(-1, -2));
            if (options[index] == current.audience) {
                audience.check(choice.getId());
            }
        }
        content.addView(audience, widgets.full());

        List<IdentityData.Profile> identities = session.ownedProfiles(data);
        List<CheckBox> contextChoices = new ArrayList<>();
        LinearLayout contexts = widgets.column();
        contexts.addView(widgets.text(widgets.label(R.string.identity_profile_contact_contexts), 14, PRIMARY, true), widgets.spaced(12, 3));
        contexts.addView(widgets.text(widgets.label(R.string.identity_privacy_contact_hint), 12, SECONDARY, false), widgets.spaced(0, 4));
        for (IdentityData.Profile identity : identities) {
            LinearLayout row = widgets.horizontal();
            CheckBox box = widgets.privacyCheck("", current.contexts.contains(identity.id));
            box.setContentDescription(session.fields(identity).name);
            row.addView(box, new LinearLayout.LayoutParams(widgets.dp(34), -2));
            String occupation = session.fields(identity).occupation;
            LinearLayout person = privacyIdentity(identity, occupation.isEmpty() ? identity.identityLabel : occupation);
            person.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            person.setOnClickListener(view -> box.toggle());
            row.addView(person, new LinearLayout.LayoutParams(0, -2, 1));
            contexts.addView(row, widgets.full());
            contextChoices.add(box);
        }
        content.addView(contexts, widgets.full());
        int contactsChoice = audience.getChildAt(IdentityData.Audience.CONTACTS.ordinal()).getId();
        contexts.setVisibility(current.audience == IdentityData.Audience.CONTACTS ? View.VISIBLE : View.GONE);
        audience.setOnCheckedChangeListener((group, checked) ->
                contexts.setVisibility(checked == contactsChoice ? View.VISIBLE : View.GONE));

        content.addView(widgets.text(widgets.label(R.string.identity_privacy_sections), 14, PRIMARY, true), widgets.spaced(12, 3));
        CheckBox spaces = widgets.privacyCheck(widgets.label(R.string.identity_profile_show_spaces), current.spaces);
        CheckBox career = widgets.privacyCheck(widgets.label(R.string.identity_profile_show_career), current.career);
        CheckBox main = widgets.privacyCheck(widgets.label(R.string.identity_profile_show_main), current.mainLink);
        CheckBox wall = widgets.privacyCheck(widgets.label(R.string.identity_profile_show_wall), current.wall);
        if (profile.subprofile) {
            content.addView(spaces, widgets.full());
            content.addView(main, widgets.full());
            content.addView(widgets.text(widgets.label(R.string.identity_privacy_main_link_hint), 12, SECONDARY, false), widgets.spaced(6, 0));
        } else {
            content.addView(wall, widgets.full());
            content.addView(career, widgets.full());
            content.addView(spaces, widgets.full());
        }

        Button save = widgets.button(R.string.identity_profile_save, true, () -> {
            RadioButton selection = audience.findViewById(audience.getCheckedRadioButtonId());
            IdentityData.Audience next = options[audience.indexOfChild(selection)];
            Set<String> checkedContexts = new LinkedHashSet<>();
            for (int index = 0; index < identities.size(); index++) {
                if (contextChoices.get(index).isChecked()) {
                    checkedContexts.add(identities.get(index).id);
                }
            }
            session.setPrivacy(profile, new IdentityData.Privacy(next, checkedContexts, wall.isChecked(),
                    career.isChecked(), spaces.isChecked(), main.isChecked(), current.gifts));
            dialog.dismiss();
            host.render();
        });
        save.setTextColor(PRIMARY);
        save.setBackground(widgets.primaryAction());
        content.addView(save, widgets.spaced(15, 0));

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackground(widgets.panel(GradientDrawable.Orientation.TL_BR,
                new int[] {0xf525292c, 0xf0191c1f}, 18));
        scroll.setClipToOutline(true);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        dialog.setContentView(scroll);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setDimAmount(.27f);
        dialog.show();
        int screenWidth = context.getResources().getConfiguration().screenWidthDp;
        window.setLayout(widgets.dp(Math.min(336, screenWidth - 24)), -2);
    }

    private LinearLayout privacyIdentity(IdentityData.Profile profile, String description) {
        LinearLayout row = widgets.horizontal();
        IdentityPresentation identity = session.presentation(profile);
        View avatar = IdentityMark.avatar(context, identity, widgets::artwork, 32);
        avatar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(avatar, widgets.square(32));
        LinearLayout labels = widgets.column();
        labels.addView(widgets.text(identity.name, 14, PRIMARY, true), widgets.full());
        labels.addView(widgets.text(description, 12, SECONDARY, false), widgets.full());
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(0, -2, 1);
        position.setMarginStart(widgets.dp(9));
        row.addView(labels, position);
        return row;
    }

}

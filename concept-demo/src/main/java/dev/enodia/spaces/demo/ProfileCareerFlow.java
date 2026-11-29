package dev.enodia.spaces.demo;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import dev.enodia.spaces.ui.identity.IdentityMark;
import dev.enodia.spaces.ui.identity.IdentityPresentation;

import static dev.enodia.spaces.demo.ProfilePalette.PRIMARY;
import static dev.enodia.spaces.demo.ProfilePalette.SECONDARY;
import static dev.enodia.spaces.demo.ProfilePalette.blend;

final class ProfileCareerFlow {
    private final Context context;
    private final IdentityData data;
    private final ProfileSession session;
    private final ProfileFlow.Host host;
    private final ProfileWidgets widgets;
    private final ProfilePalette palette;

    private final Consumer<IdentityData.Profile> share;

    ProfileCareerFlow(Context context, IdentityData data, ProfileSession session, ProfileFlow.Host host,
                  ProfileWidgets widgets, Consumer<IdentityData.Profile> share) {
        this.context = context;
        this.data = data;
        this.session = session;
        this.host = host;
        this.widgets = widgets;
        this.palette = widgets.palette;
        this.share = share;
    }

    void addTo(LinearLayout content, IdentityData.Profile profile, boolean owner,
                           IdentityData.Privacy privacy) {
        if (!owner && !privacy.career) {
            LinearLayout restricted = widgets.card(R.string.identity_profile_career_restricted,
                    widgets.label(R.string.identity_profile_career_restricted_description));
            boolean requested = session.careerRequested(profile);
            Button request = widgets.button(requested ? R.string.identity_career_access_requested
                    : R.string.identity_career_request_access, false, () -> {
                session.requestCareer(profile);
                Toast.makeText(context, R.string.identity_career_request_marked, Toast.LENGTH_SHORT).show();
                host.render();
            });
            request.setEnabled(!requested);
            restricted.addView(request, widgets.spaced(8, 0));
            content.addView(restricted, widgets.full());
            return;
        }

        ProfileSession.Career career = session.career(profile);
        Runnable edit = owner ? () -> editCareer(profile) : null;
        LinearLayout current = careerCard(R.string.identity_profile_current_work, edit);
        if (career.current == null || career.current.title.isEmpty() && career.current.company.isEmpty()
                && career.current.period.isEmpty()) {
            current.addView(widgets.text(widgets.label(R.string.identity_career_current_empty), 14, SECONDARY, false), widgets.spaced(6, 0));
        } else {
            addCareerRole(current, career.current, true);
        }
        content.addView(current, widgets.full());

        LinearLayout history = widgets.card(R.string.identity_profile_work_history, "");
        if (profile.experience.size() <= 1) {
            history.addView(widgets.text(widgets.label(R.string.identity_career_history_empty), 14, SECONDARY, false), widgets.spaced(6, 0));
        } else {
            for (int index = 1; index < profile.experience.size(); index++) {
                addCareerRole(history, profile.experience.get(index), false);
            }
        }
        content.addView(history, widgets.spaced(8, 0));

        LinearLayout skills = careerCard(R.string.identity_profile_skills, edit);
        if (!career.skills.isEmpty()) {
            widgets.addProfileChips(skills, career.skills);
        }
        content.addView(skills, widgets.spaced(8, 0));
        content.addView(portfolio(), widgets.spaced(8, 0));

        LinearLayout cooperation = widgets.card(0, "");
        LinearLayout availability = widgets.horizontal();
        TextView status = widgets.text(availabilityLabel(session.openToWork(profile)), 16, PRIMARY, true);
        availability.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
        if (owner) {
            Switch toggle = new Switch(context);
            toggle.setContentDescription(widgets.label(R.string.identity_profile_open_work));
            toggle.setChecked(session.openToWork(profile));
            toggle.setOnCheckedChangeListener((button, enabled) -> {
                session.setOpenToWork(profile, enabled);
                status.setText(availabilityLabel(enabled));
            });
            availability.addView(toggle, widgets.fit());
        }
        cooperation.addView(availability, widgets.full());
        cooperation.addView(widgets.text(widgets.label(R.string.identity_profile_cooperation), 14, SECONDARY, false), widgets.spaced(4, 0));
        content.addView(cooperation, widgets.spaced(8, 0));

        LinearLayout recommendations = widgets.card(R.string.identity_career_recommendations,
                widgets.label(R.string.identity_career_reviews));
        recommendations.setBackground(widgets.clickable(palette.surface, 16));
        recommendations.setOnClickListener(view -> showRecommendations());
        content.addView(recommendations, widgets.spaced(8, 0));

        boolean marked = session.cooperationMarked(profile);
        int action = owner ? R.string.identity_career_share
                : marked ? R.string.identity_career_interest_marked : R.string.identity_career_collaborate;
        Button actionButton = widgets.button(action, true, owner ? () -> share.accept(profile) : () -> markCooperation(profile));
        actionButton.setEnabled(owner || !marked);
        actionButton.setBackground(widgets.primaryAction());
        actionButton.setTextColor(Color.WHITE);
        actionButton.setTextSize(14);
        actionButton.setMinimumHeight(widgets.dp(46));
        content.addView(actionButton, widgets.spaced(12, 0));
    }

    private LinearLayout careerCard(int title, Runnable edit) {
        LinearLayout panel = widgets.card(0, "");
        LinearLayout heading = widgets.horizontal();
        heading.addView(widgets.text(widgets.label(title), 16, PRIMARY, true), new LinearLayout.LayoutParams(0, -2, 1));
        if (edit != null) {
            ImageButton pencil = widgets.iconButton("edit", R.string.identity_profile_edit, edit);
            pencil.setPadding(widgets.dp(8), widgets.dp(8), widgets.dp(8), widgets.dp(8));
            pencil.setBackground(widgets.clickable(blend(palette.surface, palette.accent, .10f), 20));
            heading.addView(pencil, widgets.square(36));
        }
        panel.addView(heading, widgets.full());
        return panel;
    }

    private void addCareerRole(LinearLayout target, IdentityData.Experience role, boolean current) {
        LinearLayout row = widgets.horizontal();
        if (current) {
            ImageView mark = new ImageView(context);
            mark.setImageResource(dev.enodia.spaces.ui.R.drawable.dashboard_icon_briefcase);
            mark.setImageTintList(ColorStateList.valueOf(palette.accent));
            mark.setPadding(widgets.dp(9), widgets.dp(9), widgets.dp(9), widgets.dp(9));
            mark.setBackground(widgets.panel(blend(palette.surface, palette.accent, .10f), 12));
            mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams markPosition = widgets.square(36);
            markPosition.setMarginEnd(widgets.dp(9));
            row.addView(mark, markPosition);
        }
        LinearLayout copy = widgets.column();
        if (!role.title.isEmpty()) {
            copy.addView(widgets.text(role.title, 15, PRIMARY, true), widgets.full());
        }
        String caption = role.company.isEmpty() ? role.period
                : role.period.isEmpty() ? role.company : role.company + " · " + role.period;
        if (!caption.isEmpty()) {
            copy.addView(widgets.text(caption, 12, SECONDARY, false), widgets.spaced(3, 0));
        }
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        target.addView(row, widgets.spaced(7, 0));
    }

    private void editCareer(IdentityData.Profile profile) {
        ProfileSession.Career current = session.career(profile);
        IdentityData.Experience role = current.current == null ? new IdentityData.Experience("", "", "") : current.current;
        Dialog editor = new Dialog(context);
        editor.requestWindowFeature(Window.FEATURE_NO_TITLE);
        editor.setCanceledOnTouchOutside(true);
        LinearLayout content = widgets.column();
        content.setPadding(widgets.dp(14), widgets.dp(8), widgets.dp(14), widgets.dp(14));
        LinearLayout bar = widgets.horizontal();
        bar.addView(widgets.text(widgets.label(R.string.identity_profile_career), 17, PRIMARY, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        ImageButton close = new ImageButton(context);
        close.setImageResource(dev.enodia.spaces.ui.R.drawable.concept_popup_close);
        close.setImageTintList(ColorStateList.valueOf(SECONDARY));
        close.setPadding(widgets.dp(10), widgets.dp(10), widgets.dp(10), widgets.dp(10));
        close.setScaleType(ImageView.ScaleType.FIT_CENTER);
        close.setBackground(widgets.clickable(palette.surface, 20));
        close.setContentDescription(widgets.label(R.string.close));
        close.setOnClickListener(view -> editor.dismiss());
        bar.addView(close, widgets.square(38));
        content.addView(bar, widgets.full());
        EditText title = widgets.styledProfileField(content, R.string.identity_career_position, role.title, 500, false);
        EditText company = widgets.styledProfileField(content, R.string.identity_career_company, role.company, 500, false);
        EditText period = widgets.styledProfileField(content, R.string.identity_career_period, role.period, 500, false);
        EditText skills = widgets.styledProfileField(content, R.string.identity_career_skills_csv,
                String.join(", ", current.skills), 500, false);
        Button submit = widgets.button(R.string.identity_profile_save, true, () -> {
            List<String> updated = new ArrayList<>();
            for (String entry : skills.getText().toString().split(",")) {
                String skill = entry.trim();
                if (!skill.isEmpty()) {
                    updated.add(skill);
                    if (updated.size() == 20) {
                        break;
                    }
                }
            }
            session.editCareer(profile, new IdentityData.Experience(title.getText().toString().trim(),
                    company.getText().toString().trim(), period.getText().toString().trim()), updated);
            editor.dismiss();
            host.render();
            Toast.makeText(context, R.string.identity_career_updated, Toast.LENGTH_SHORT).show();
        });
        submit.setTextColor(Color.WHITE);
        submit.setBackground(widgets.primaryAction());
        content.addView(submit, widgets.spaced(14, 0));
        ScrollView scroll = new ScrollView(context);
        scroll.setBackground(widgets.panel(palette.glass, 23));
        scroll.setClipToOutline(true);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        editor.setContentView(scroll);
        Window window = editor.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setDimAmount(.24f);
            window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
        editor.show();
        if (window != null) {
            window.setLayout(widgets.dp(Math.min(360, context.getResources().getConfiguration().screenWidthDp - 24)), -2);
        }
    }

    private View portfolio() {
        LinearLayout panel = widgets.card(R.string.identity_career_portfolio, "");
        LinearLayout projects = widgets.horizontal();
        addProject(projects, R.string.identity_career_nova, R.string.identity_career_nova_caption,
                R.string.identity_career_nova_summary, R.drawable.identity_workspace, "personal");
        addProject(projects, R.string.identity_career_trail, R.string.identity_career_trail_caption,
                R.string.identity_career_trail_summary, R.drawable.identity_career_trail_cover, "travel");
        panel.addView(projects, widgets.spaced(8, 0));
        return panel;
    }

    private void addProject(LinearLayout projects, int name, int caption, int summary, int image, String spaceId) {
        LinearLayout tile = widgets.column();
        tile.setBackground(widgets.clickable(0xff222629, 12));
        tile.setPadding(widgets.dp(7), widgets.dp(7), widgets.dp(7), widgets.dp(9));
        tile.addView(projectImage(image), new LinearLayout.LayoutParams(-1, widgets.dp(84)));
        tile.addView(widgets.text(widgets.label(name), 14, PRIMARY, true), widgets.spaced(7, 0));
        tile.addView(widgets.text(widgets.label(caption), 12, SECONDARY, false), widgets.spaced(4, 0));
        tile.setOnClickListener(view -> showProject(name, summary, image, spaceId));
        LinearLayout.LayoutParams width = new LinearLayout.LayoutParams(0, -2, 1);
        if (projects.getChildCount() != 0) {
            width.setMarginStart(widgets.dp(8));
        }
        projects.addView(tile, width);
    }

    private void showProject(int name, int summary, int image, String spaceId) {
        LinearLayout content = widgets.column();
        content.addView(projectImage(image), new LinearLayout.LayoutParams(-1, widgets.dp(160)));
        content.addView(widgets.card(summary, widgets.label(R.string.identity_career_project_body)), widgets.spaced(10, 0));
        AlertDialog.Builder dialog = new AlertDialog.Builder(context).setTitle(name).setView(widgets.dialogBody(content))
                .setNegativeButton(R.string.identity_profile_done, null);
        IdentityData.Space target = data.space(spaceId);
        if (target != null && target.publicSpace) {
            dialog.setPositiveButton(R.string.identity_career_open_project_space,
                    (sheet, ignored) -> host.open("space:" + target.id));
        }
        dialog.show();
    }

    private ImageView projectImage(int asset) {
        ImageView image = new ImageView(context);
        image.setImageResource(asset);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setBackground(widgets.panel(palette.surface, 9));
        image.setClipToOutline(true);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private String availabilityLabel(boolean openToWork) {
        return widgets.label(openToWork ? R.string.identity_profile_open_work : R.string.identity_profile_in_team);
    }

    private void showRecommendations() {
        List<IdentityData.Profile> colleagues = data.contacts("personal");
        IdentityData.Profile colleague = colleagues.isEmpty() ? data.profile("personal") : colleagues.get(0);
        LinearLayout content = widgets.column();
        LinearLayout recommendation = widgets.card(0, "");
        LinearLayout identity = widgets.horizontal();
        IdentityPresentation person = session.presentation(colleague);
        identity.addView(IdentityMark.avatar(context, person, widgets::artwork, 42), widgets.square(42));
        LinearLayout details = widgets.column();
        details.addView(IdentityMark.name(context, person, widgets::artwork, 15, PRIMARY, false), widgets.full());
        details.addView(widgets.text(session.fields(colleague).occupation, 13, SECONDARY, false), widgets.spaced(4, 0));
        LinearLayout.LayoutParams labels = new LinearLayout.LayoutParams(0, -2, 1);
        labels.setMarginStart(widgets.dp(10));
        identity.addView(details, labels);
        recommendation.addView(identity, widgets.full());
        recommendation.addView(widgets.text(widgets.label(R.string.identity_career_recommendation_body), 14, PRIMARY, false), widgets.spaced(10, 0));
        content.addView(recommendation, widgets.full());
        new AlertDialog.Builder(context).setTitle(R.string.identity_career_recommendations).setView(widgets.dialogBody(content))
                .setPositiveButton(R.string.identity_profile_done, null).show();
    }

    private void markCooperation(IdentityData.Profile profile) {
        new AlertDialog.Builder(context).setTitle(R.string.identity_career_collaborate)
                .setMessage(R.string.identity_career_local_interest)
                .setNegativeButton(R.string.identity_profile_cancel, null)
                .setPositiveButton(R.string.identity_career_mark_interest, (dialog, ignored) -> {
                    session.markCooperation(profile);
                    host.render();
                }).show();
    }

}

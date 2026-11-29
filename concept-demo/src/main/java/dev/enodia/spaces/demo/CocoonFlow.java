package dev.enodia.spaces.demo;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import dev.enodia.spaces.ui.menu.ConceptPopup;
import dev.enodia.spaces.ui.style.ConceptTypography;

import static dev.enodia.spaces.demo.CocoonSession.Page.*;

final class CocoonFlow {
    private static final int BACKGROUND = 0xff111315;
    private static final int INK = 0xffe8ecee;
    private static final int MUTED = 0xffa4acb1;
    private static final int ACCENT = 0xffb49aff;
    private static final int LINE = 0x247e898f;

    private static final int POSITIVE = 0xff85d8aa;
    private static final int[] SAMPLE_EARNINGS = {
            6, 13, 23, 32, 26, 30, 31, 43, 25, 44, 48, 52, 66, 77, 58, 50, 67, 52, 45, 47, 62, 81, 100
    };

    private final Context context;
    private final Typeface displayTypeface;
    private final CocoonSession session;
    private final Runnable render;
    private final Runnable back;
    private final Runnable close;
    private LinearLayout body;

    CocoonFlow(Context context, CocoonSession session, Runnable render, Runnable back, Runnable close) {
        this.context = context;
        displayTypeface = ConceptTypography.family(context);
        this.session = session;
        this.render = render;
        this.back = back;
        this.close = close;
    }

    View view() {
        if (session.page() == INTRO) {
            return introduction();
        }
        LinearLayout page = column();
        page.setBackgroundColor(BACKGROUND);
        page.addView(main() ? introductionHeader() : secondaryHeader(),
                new LinearLayout.LayoutParams(-1, reference(70)));
        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        int width = context.getResources().getDisplayMetrics().widthPixels;
        body = column();
        body.setPadding(reference(18), reference(10), reference(18), reference(18));
        scroll.addView(body, new ScrollView.LayoutParams(Math.min(width, reference(600)), -2, Gravity.CENTER_HORIZONTAL));
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        populate();
        if (main()) {
            LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(
                    Math.min(width - reference(26), reference(568)), -2);
            position.gravity = Gravity.CENTER_HORIZONTAL;
            position.topMargin = reference(7);
            position.bottomMargin = reference(12);
            page.addView(navigationBar(), position);
        }
        return page;
    }

    private View introduction() {
        LinearLayout page = column();
        GradientDrawable pageGlow = new GradientDrawable();
        pageGlow.setColors(new int[] {0xff1a1820, BACKGROUND});
        pageGlow.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        pageGlow.setGradientCenter(.5f, .20f);
        pageGlow.setGradientRadius(reference(330));
        page.setBackground(pageGlow);
        page.addView(introductionHeader(), new LinearLayout.LayoutParams(-1, reference(70)));

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout welcome = column();
        welcome.setGravity(Gravity.CENTER_HORIZONTAL);
        welcome.setPadding(reference(16), reference(22), reference(16), reference(33));
        scroll.addView(welcome, new ScrollView.LayoutParams(-1, -2));
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        FrameLayout mark = new FrameLayout(context);
        GradientDrawable halo = new GradientDrawable();
        halo.setColors(new int[] {0x2e7f61d9, Color.TRANSPARENT});
        halo.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        halo.setGradientRadius(reference(76));
        mark.setBackground(halo);
        ImageView image = new ImageView(context);
        image.setImageResource(R.drawable.extension_cocoon);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        mark.addView(image, new FrameLayout.LayoutParams(reference(108), reference(112), Gravity.CENTER));
        welcome.addView(mark, new LinearLayout.LayoutParams(reference(156), reference(126)));

        TextView title = cocoonText("Cocoon", 42, 0xffe8ecee, 750);
        title.setGravity(Gravity.CENTER);
        title.setLetterSpacing(-1.3f / 42f);
        LinearLayout.LayoutParams titlePosition = new LinearLayout.LayoutParams(-1, -2);
        titlePosition.topMargin = reference(8);
        welcome.addView(title, titlePosition);
        TextView description = cocoonText(get(R.string.cocoon_intro), 14, 0xffa4acb1, 400);
        description.setGravity(Gravity.CENTER);
        LiveMetrics.lineHeight(description, 1.55f);
        LinearLayout.LayoutParams descriptionPosition = new LinearLayout.LayoutParams(reference(260), -2);
        descriptionPosition.topMargin = reference(12);
        welcome.addView(description, descriptionPosition);

        int available = context.getResources().getDisplayMetrics().widthPixels - reference(32);
        LinearLayout benefits = column();
        LinearLayout.LayoutParams benefitsPosition = new LinearLayout.LayoutParams(
                Math.min(reference(354), available), -2);
        benefitsPosition.topMargin = reference(28);
        welcome.addView(benefits, benefitsPosition);
        introductionBenefit(benefits, R.drawable.cocoon_bolt, R.string.cocoon_power, R.string.cocoon_power_info);
        introductionBenefit(benefits, R.drawable.cocoon_database, R.string.cocoon_rewards, R.string.cocoon_rewards_info);
        introductionBenefit(benefits, R.drawable.cocoon_shield, R.string.cocoon_secure, R.string.cocoon_secure_info);

        View gap = new View(context);
        gap.setMinimumHeight(reference(32));
        welcome.addView(gap, new LinearLayout.LayoutParams(1, reference(32), 1));
        LinearLayout actions = column();
        actions.setGravity(Gravity.CENTER_HORIZONTAL);
        welcome.addView(actions, new LinearLayout.LayoutParams(Math.min(reference(438), available), -2));
        LinearLayout connect = introductionAction(R.string.cocoon_connect, R.drawable.live_chevron, false,
                15, Color.WHITE, this::connect);
        GradientDrawable brand = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xffb18af7, 0xff7750e5});
        brand.setCornerRadius(reference(18));
        brand.setStroke(reference(1), 0x38ceb8ff);
        connect.setBackground(new RippleDrawable(ColorStateList.valueOf(0x36ffffff), brand, null));
        actions.addView(connect, new LinearLayout.LayoutParams(-1, reference(54)));
        LinearLayout help = introductionAction(R.string.cocoon_help, R.drawable.space_ui_book, true,
                13, 0xffb49aff, () -> open(HELP));
        LinearLayout.LayoutParams helpPosition = new LinearLayout.LayoutParams(-2, reference(42));
        helpPosition.topMargin = reference(9);
        actions.addView(help, helpPosition);
        if (!session.nodes.isEmpty()) {
            LinearLayout existing = introductionAction(R.string.cocoon_open_existing, 0, false,
                    11, 0xffa4acb1, () -> tab(OVERVIEW));
            LinearLayout.LayoutParams existingPosition = new LinearLayout.LayoutParams(-2, reference(30));
            existingPosition.topMargin = reference(9);
            actions.addView(existing, existingPosition);
        }
        return page;
    }

    private View introductionHeader() {
        FrameLayout header = new FrameLayout(context);
        LinearLayout title = column();
        title.setGravity(Gravity.CENTER_HORIZONTAL);
        title.addView(cocoonText("Cocoon", 18, 0xffe8ecee, 700));
        LinearLayout.LayoutParams subtitlePosition = new LinearLayout.LayoutParams(-2, -2);
        subtitlePosition.topMargin = reference(2);
        title.addView(cocoonText(get(R.string.cocoon_mini_app), 10, 0xffa4acb1, 400), subtitlePosition);
        header.addView(title, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));

        TextView exit = cocoonText(get(R.string.cocoon_close), 13, 0xff99d6e8, 400);
        exit.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        exit.setPaddingRelative(reference(18), 0, reference(8), 0);
        exit.setFocusable(true);
        exit.setOnClickListener(view -> close.run());
        header.addView(exit, new FrameLayout.LayoutParams(-2, -1, Gravity.START));

        ImageView menu = cocoonGlyph(R.drawable.identity_ic_more, 0xffe8ecee);
        menu.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        menu.setContentDescription(get(R.string.cocoon_menu));
        GradientDrawable glass = rounded(0xff202326, 24, 0x22e8ecee);
        menu.setBackground(new RippleDrawable(ColorStateList.valueOf(0x2affffff), glass, null));
        menu.setPadding(reference(10), reference(10), reference(10), reference(10));
        menu.setFocusable(true);
        menu.setOnClickListener(this::menu);
        FrameLayout.LayoutParams menuPosition = new FrameLayout.LayoutParams(
                reference(42), reference(42), Gravity.END | Gravity.CENTER_VERTICAL);
        menuPosition.setMarginEnd(reference(18));
        header.addView(menu, menuPosition);
        return header;
    }

    private void introductionBenefit(LinearLayout benefits, int icon, int name, int details) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(reference(56));
        ImageView mark = cocoonGlyph(icon, 0xffd3c6fb);
        mark.setPadding(reference(11), reference(11), reference(11), reference(11));
        GradientDrawable tile = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0x249b79dd, 0x0d7251b2});
        tile.setCornerRadius(reference(15));
        tile.setStroke(reference(1), 0x1abaa5f2);
        mark.setBackground(tile);
        LinearLayout.LayoutParams markPosition = new LinearLayout.LayoutParams(reference(48), reference(48));
        markPosition.setMarginEnd(reference(14));
        row.addView(mark, markPosition);
        LinearLayout text = column();
        text.addView(cocoonText(get(name), 15, 0xffe8ecee, 650));
        TextView detail = cocoonText(get(details), 12, 0xffa4acb1, 400);
        LiveMetrics.lineHeight(detail, 1.5f);
        LinearLayout.LayoutParams detailPosition = new LinearLayout.LayoutParams(-1, -2);
        detailPosition.topMargin = reference(4);
        text.addView(detail, detailPosition);
        row.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams rowPosition = new LinearLayout.LayoutParams(-1, -2);
        if (benefits.getChildCount() > 0) {
            rowPosition.topMargin = reference(20);
        }
        benefits.addView(row, rowPosition);
    }

    private LinearLayout introductionAction(int title, int icon, boolean iconFirst, int size, int color, Runnable click) {
        LinearLayout action = new LinearLayout(context);
        action.setGravity(Gravity.CENTER);
        action.setPadding(reference(10), 0, reference(10), 0);
        action.setFocusable(true);
        action.setOnClickListener(view -> click.run());
        String label = get(title);
        action.setContentDescription(label);
        TextView text = cocoonText(label, size, color, title == R.string.cocoon_connect ? 650 : 400);
        if (icon == 0) {
            action.addView(text);
            return action;
        }
        ImageView glyph = cocoonGlyph(icon, color);
        LinearLayout.LayoutParams glyphPosition = new LinearLayout.LayoutParams(reference(20), reference(20));
        if (iconFirst) {
            glyphPosition.setMarginEnd(reference(9));
            action.addView(glyph, glyphPosition);
            action.addView(text);
        } else {
            glyphPosition.setMarginStart(reference(16));
            action.addView(text);
            action.addView(glyph, glyphPosition);
        }
        return action;
    }

    private TextView cocoonText(String copy, int referenceSize, int color, int weight) {
        TextView text = new TextView(context);
        text.setText(copy);
        text.setTextColor(color);
        text.setTextSize(LiveMetrics.projected(referenceSize));
        text.setTypeface(ConceptTypography.weight(displayTypeface, weight));
        text.setIncludeFontPadding(false);
        return text;
    }

    private ImageView cocoonGlyph(int icon, int color) {
        ImageView image = new ImageView(context);
        image.setImageResource(icon);
        if (color != 0) {
            image.setColorFilter(color);
        }
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private int reference(float webPixels) {
        return LiveMetrics.pixels(context, webPixels);
    }

    private void populate() {
        switch (session.page()) {
            case HELP:
                heading(R.string.cocoon_how, R.string.cocoon_how_body);
                add(instructions(
                        R.string.cocoon_prepare, R.string.cocoon_prepare_body,
                        R.string.cocoon_install_worker, R.string.cocoon_help_worker_body,
                        R.string.cocoon_earn_reward, R.string.cocoon_help_wallet_body));
                add(linePanel(R.drawable.cocoon_database, R.string.cocoon_requirements,
                        R.string.cocoon_system_software, () -> open(REQUIREMENTS)));
                action(R.string.cocoon_connect, R.drawable.live_chevron, true, this::connect);
                break;
            case NAME:
                connectionSteps(0);
                heading(R.string.cocoon_new_node, R.string.cocoon_name_info);
                edit(R.string.cocoon_server_title, session.draft, R.string.cocoon_continue,
                        R.drawable.live_chevron, true, value -> {
                            session.draft = value;
                            open(WORKER_SETUP);
                        });
                break;
            case WORKER_SETUP:
                connectionSteps(1);
                heading(R.string.cocoon_worker, R.string.cocoon_worker_info);
                LinearLayout setup = panel();
                setup.addView(summary(R.drawable.cocoon_box, session.draft, "NVIDIA H100 · TEE", MUTED));
                put(setup, paragraph(get(R.string.cocoon_worker_launch)), 16);
                put(setup, line(R.drawable.space_ui_file, get(R.string.cocoon_worker_details),
                        get(R.string.cocoon_worker_details_body), null, () -> open(WORKER_DETAILS)), 6);
                add(setup);
                action(R.string.cocoon_worker_ready, R.drawable.space_ui_check, true, () -> open(WALLET_SETUP));
                break;
            case WORKER_DETAILS:
                ImageView mark = cocoonGlyph(R.drawable.extension_cocoon, 0);
                LinearLayout.LayoutParams markPosition = new LinearLayout.LayoutParams(reference(44), reference(44));
                markPosition.setMarginStart(reference(2));
                body.addView(mark, markPosition);
                heading(R.string.cocoon_install_worker, R.string.cocoon_worker_body);
                add(instructions(
                        R.string.cocoon_hardware_prepare, R.string.cocoon_hardware_body,
                        R.string.cocoon_install_worker, R.string.cocoon_install_body,
                        R.string.cocoon_start_node, R.string.cocoon_start_body));
                add(linePanel(R.drawable.space_ui_info, R.string.cocoon_requirements,
                        R.string.cocoon_compatible, () -> open(REQUIREMENTS)));
                if (session.history.contains(WORKER_SETUP)) {
                    action(R.string.cocoon_continue, R.drawable.live_chevron, true, () -> {
                        session.back();
                        open(WALLET_SETUP);
                    });
                } else {
                    action(R.string.cocoon_add_node, dev.enodia.spaces.ui.R.drawable.dashboard_icon_plus, true, this::connect);
                }
                break;
            case REQUIREMENTS:
                heading(R.string.cocoon_requirements, R.string.cocoon_requirements_info);
                LinearLayout requirements = panel();
                requirements.addView(requirement(get(R.string.cocoon_h100), R.string.cocoon_h100_body));
                separated(requirements, requirement("Intel TDX", R.string.cocoon_tdx_body));
                separated(requirements, requirement("Linux 6.16+", R.string.cocoon_linux_body));
                separated(requirements, requirement("QEMU 10.1+", R.string.cocoon_qemu_body));
                add(requirements);
                action(R.string.cocoon_to_worker, R.drawable.identity_ic_back, false, () -> {
                    if (session.history.contains(WORKER_DETAILS)) {
                        back.run();
                    } else {
                        open(WORKER_DETAILS);
                    }
                });
                break;
            case WALLET_SETUP:
                connectionSteps(2);
                heading(R.string.cocoon_choose_wallet, R.string.cocoon_choose_wallet_body);
                LinearLayout walletChoice = panel();
                walletChoice.addView(walletRow(true));
                add(walletChoice);
                action(R.string.cocoon_finish, dev.enodia.spaces.ui.R.drawable.dashboard_icon_plus, true, () -> {
                    session.finishConnection();
                    render.run();
                });
                break;
            case SUCCESS:
                success();
                break;
            case OVERVIEW:
                overview();
                break;
            case NODES:
                nodes();
                break;
            case NODE:
                nodeDetails();
                break;
            case RENAME:
                edit(R.string.cocoon_rename, session.draft, R.string.cocoon_save, 0, false, value -> {
                    session.selected.name = value;
                    back.run();
                });
                break;
            case REMOVE:
                heading(get(R.string.cocoon_remove_title, name(session.selected)), R.string.cocoon_remove_info);
                action(R.string.cocoon_remove, R.drawable.cocoon_trash, true, () -> {
                    session.nodes.remove(session.selected);
                    session.selected = null;
                    tab(NODES);
                });
                action(R.string.cocoon_keep, 0, false, back);
                break;
            case PAYOUTS:
                payouts();
                break;
            case SETTINGS:
                settings();
                break;
            case WALLET:
                wallet();
                break;
            case ACTIVITY:
                activity();
                break;
        }
    }

    private void nodes() {
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(cocoonText(get(R.string.cocoon_nodes), 20, INK, 700),
                new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout addNode = actionButton(R.string.cocoon_add,
                dev.enodia.spaces.ui.R.drawable.dashboard_icon_plus, false, this::connect);
        header.addView(addNode, new LinearLayout.LayoutParams(-2, reference(36)));
        body.addView(header);
        LinearLayout entries = panel();
        for (CocoonSession.Node node : session.nodes) {
            View dot = statusDot(node.paused);
            separated(entries, line(R.drawable.space_ui_layers, name(node),
                    "NVIDIA H100 · " + status(node), dot, () -> select(node)));
        }
        if (session.nodes.isEmpty()) {
            entries.addView(paragraph(get(R.string.cocoon_no_nodes)));
        }
        add(entries);
    }

    private void select(CocoonSession.Node node) {
        session.selected = node;
        open(NODE);
    }

    private void nodeDetails() {
        CocoonSession.Node node = session.selected;
        if (node == null) {
            nodes();
            return;
        }
        LinearLayout information = panel();
        LinearLayout heading = summary(R.drawable.space_ui_layers, name(node), status(node), node.paused ? MUTED : POSITIVE);
        information.addView(heading);
        facts(information, R.string.cocoon_gpu, "NVIDIA H100", 18);
        facts(information, R.string.cocoon_location, location(node), 0);
        facts(information, R.string.cocoon_execution, "TEE", 0);
        add(information);

        LinearLayout actions = panel();
        actions.addView(line(R.drawable.space_ui_edit, get(R.string.cocoon_rename), name(node), null, () -> {
            session.draft = name(node);
            open(RENAME);
        }));
        separated(actions, line(node.paused ? R.drawable.space_ui_check : R.drawable.space_ui_clock,
                get(node.paused ? R.string.cocoon_resume : R.string.cocoon_pause),
                get(node.paused ? R.string.cocoon_resume_body : R.string.cocoon_pause_body), null, () -> {
                    node.paused = !node.paused;
                    render.run();
                }));
        separated(actions, line(R.drawable.cocoon_trash, get(R.string.cocoon_remove),
                get(R.string.cocoon_remove_body), null, () -> open(REMOVE)));
        add(actions);
    }

    private void success() {
        LinearLayout success = column();
        success.setGravity(Gravity.CENTER_HORIZONTAL);
        success.setPadding(0, reference(36), 0, reference(14));
        ImageView check = cocoonGlyph(R.drawable.space_ui_check, POSITIVE);
        check.setPadding(reference(14), reference(14), reference(14), reference(14));
        check.setBackground(rounded(0x2385d8aa, 20, 0x2685d8aa));
        success.addView(check, new LinearLayout.LayoutParams(reference(66), reference(66)));
        TextView title = cocoonText(get(R.string.cocoon_connected), 26, INK, 750);
        title.setGravity(Gravity.CENTER);
        put(success, title, 18);
        TextView details = paragraph(get(R.string.cocoon_success_body, session.draft));
        details.setGravity(Gravity.CENTER);
        put(success, details, 8);
        add(success);
        action(R.string.cocoon_open_panel, R.drawable.cocoon_chart, true, () -> tab(OVERVIEW));
        action(R.string.cocoon_my_nodes, 0, false, () -> tab(NODES));
    }

    private void payouts() {
        section(R.string.cocoon_payouts);
        LinearLayout total = panel();
        total.addView(cocoonText(get(R.string.cocoon_payout_period), 12, MUTED, 400));
        put(total, cocoonText(get(R.string.cocoon_sample_amount), 30, INK, 700), 9);
        put(total, cocoonText(get(R.string.cocoon_payout_network), 11, MUTED, 400), 9);
        add(total);
        LinearLayout transactions = panel();
        payout(transactions, R.string.cocoon_november_13, 17.4);
        payout(transactions, R.string.cocoon_november_10, 12.8);
        payout(transactions, R.string.cocoon_november_7, 8.5);
        add(transactions);
    }

    private void payout(LinearLayout transactions, int date, double amount) {
        java.text.NumberFormat number = java.text.NumberFormat.getNumberInstance(
                context.getResources().getConfiguration().getLocales().get(0));
        number.setMinimumFractionDigits(2);
        number.setMaximumFractionDigits(2);
        TextView sum = cocoonText("+" + number.format(amount) + " TON", 13, POSITIVE, 650);
        separated(transactions, line(R.drawable.cocoon_briefcase, get(R.string.cocoon_payout_reward),
                get(R.string.cocoon_payout_credited, get(date)), sum, null));
    }

    private void settings() {
        section(R.string.cocoon_settings);
        LinearLayout entries = panel();
        entries.addView(line(R.drawable.cocoon_briefcase, get(R.string.cocoon_wallet),
                get(session.walletConnected ? R.string.cocoon_wallet_connected : R.string.cocoon_wallet_connect),
                null, () -> open(WALLET)));
        View toggle = notificationToggle();
        View notifications = line(R.drawable.room_bell, get(R.string.cocoon_notifications),
                get(R.string.cocoon_notifications_body), toggle, () -> {
                    session.notifications = !session.notifications;
                    render.run();
                });
        notifications.setSelected(session.notifications);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            notifications.setStateDescription(get(session.notifications ? R.string.cocoon_enabled : R.string.cocoon_disabled));
        }
        separated(entries, notifications);
        separated(entries, line(R.drawable.cocoon_shield, get(R.string.cocoon_access),
                get(R.string.cocoon_access_body), null, () -> tab(NODES)));
        separated(entries, line(R.drawable.space_ui_info, get(R.string.cocoon_about),
                get(R.string.cocoon_about_body), null, () -> open(HELP)));
        add(entries);
    }

    private View notificationToggle() {
        FrameLayout toggle = new FrameLayout(context);
        toggle.setMinimumWidth(reference(34));
        toggle.setMinimumHeight(reference(21));
        toggle.setPadding(reference(3), reference(3), reference(3), reference(3));
        toggle.setBackground(rounded(session.notifications ? 0xff8c6cce : 0xff363940, 14, Color.TRANSPARENT));
        toggle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        View thumb = new View(context);
        thumb.setBackground(rounded(0xfff1eef7, 12, Color.TRANSPARENT));
        int position = session.notifications ? Gravity.END : Gravity.START;
        toggle.addView(thumb, new FrameLayout.LayoutParams(reference(15), reference(15), position | Gravity.CENTER_VERTICAL));
        return toggle;
    }

    private void wallet() {
        LinearLayout information = panel();
        information.addView(walletRow(false));
        put(information, paragraph(get(R.string.cocoon_wallet_body)), 16);
        facts(information, R.string.cocoon_network, "TON", 18);
        facts(information, R.string.cocoon_wallet_purpose, get(R.string.cocoon_wallet_payouts), 0);
        put(information, actionButton(session.walletConnected ? R.string.cocoon_disconnect_wallet : R.string.cocoon_enable_wallet,
                session.walletConnected ? R.drawable.live_close : dev.enodia.spaces.ui.R.drawable.dashboard_icon_plus,
                !session.walletConnected, () -> {
                    session.walletConnected = !session.walletConnected;
                    render.run();
                }), 16);
        add(information);
    }

    private View walletRow(boolean setup) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView mark = cocoonGlyph(R.drawable.extension_wallet, 0);
        mark.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mark.setBackground(rounded(0xff25292d, 11, Color.TRANSPARENT));
        mark.setClipToOutline(true);
        row.addView(mark, new LinearLayout.LayoutParams(reference(48), reference(48)));
        LinearLayout copy = column();
        copy.addView(cocoonText("Wallet", 20, INK, 700));
        if (setup) {
            put(copy, cocoonText(get(R.string.cocoon_ton_network), 11, MUTED, 400), 4);
        }
        LinearLayout.LayoutParams copyPosition = new LinearLayout.LayoutParams(0, -2, 1f);
        copyPosition.setMarginStart(reference(12));
        row.addView(copy, copyPosition);
        if (setup) {
            row.addView(cocoonGlyph(R.drawable.space_ui_check, POSITIVE),
                    new LinearLayout.LayoutParams(reference(22), reference(22)));
        } else {
            row.addView(cocoonText(get(session.walletConnected ? R.string.cocoon_connected_short : R.string.cocoon_not_connected),
                    11, session.walletConnected ? POSITIVE : MUTED, 500));
        }
        return row;
    }

    private void activity() {
        LinearLayout stats = panel();
        stats.addView(cocoonText(get(R.string.cocoon_activity), 23, INK, 700));
        java.text.NumberFormat number = java.text.NumberFormat.getIntegerInstance(
                context.getResources().getConfiguration().getLocales().get(0));
        facts(stats, R.string.cocoon_requests, number.format(18420), 18);
        facts(stats, R.string.cocoon_uptime, get(R.string.cocoon_availability_value), 0);
        facts(stats, R.string.cocoon_accrued, get(R.string.cocoon_sample_amount), 0);
        add(stats);
        if (!session.nodes.isEmpty()) {
            LinearLayout entries = panel();
            for (CocoonSession.Node node : session.nodes) {
                separated(entries, line(R.drawable.space_ui_layers, name(node),
                        get(node.paused ? R.string.cocoon_paused : R.string.cocoon_processing), null, () -> select(node)));
            }
            add(entries);
        }
    }

    private void overview() {
        int activeNodes = 0;
        for (CocoonSession.Node node : session.nodes) {
            if (!node.paused) {
                activeNodes++;
            }
        }
        String active = context.getResources().getQuantityString(R.plurals.cocoon_active_nodes, activeNodes, activeNodes);
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(cocoonText(get(R.string.cocoon_my_nodes), 25, INK, 750),
                new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout status = new LinearLayout(context);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setPadding(dp(10), dp(6), dp(10), dp(6));
        status.setBackground(rounded(0xff242632, 20, 0xff343746));
        View dot = new View(context);
        dot.setBackground(rounded(activeNodes == 0 ? MUTED : POSITIVE, 4, Color.TRANSPARENT));
        dot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        status.addView(dot, new LinearLayout.LayoutParams(dp(7), dp(7)));
        LinearLayout.LayoutParams countPosition = new LinearLayout.LayoutParams(-2, -2);
        countPosition.setMarginStart(dp(7));
        status.addView(cocoonText(active, 11, INK, 500), countPosition);
        header.addView(status);
        body.addView(header);
        LinearLayout.LayoutParams cardPosition = new LinearLayout.LayoutParams(-1, -2);
        cardPosition.topMargin = dp(12);
        cardPosition.bottomMargin = dp(12);
        body.addView(earningsCard(), cardPosition);

        LinearLayout links = panel();
        links.addView(line(R.drawable.cocoon_database, get(R.string.cocoon_nodes),
                get(R.string.cocoon_node_counts, active, 0), null, () -> tab(NODES)));
        separated(links, line(R.drawable.cocoon_briefcase, get(R.string.cocoon_payouts),
                get(R.string.cocoon_earnings_history), null, () -> tab(PAYOUTS)));
        separated(links, line(R.drawable.cocoon_settings, get(R.string.cocoon_settings),
                get(R.string.cocoon_settings_details), null, () -> tab(SETTINGS)));
        body.addView(links);
    }

    private LinearLayout earningsCard() {
        LinearLayout card = column();
        card.setPadding(reference(19), reference(21), reference(19), reference(19));
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xff2d2838, 0xff191c1f});
        background.setCornerRadius(dp(24));
        background.setStroke(Math.max(1, reference(1)), 0x35af94ec);
        card.setBackground(background);

        LinearLayout summary = new LinearLayout(context);
        LinearLayout total = column();
        total.addView(cocoonText(get(R.string.cocoon_earned), 12, MUTED, 400));
        total.addView(cocoonText(get(R.string.cocoon_sample_amount), 36, INK, 750));
        summary.addView(total, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout period = column();
        period.setGravity(Gravity.END);
        TextView growth = cocoonText(get(R.string.cocoon_sample_growth), 12, POSITIVE, 650);
        growth.setBackground(rounded(0xff253d36, 13, Color.TRANSPARENT));
        growth.setPadding(dp(8), dp(4), dp(8), dp(4));
        period.addView(growth);
        TextView duration = cocoonText(get(R.string.cocoon_last_month), 10, MUTED, 400);
        duration.setPadding(0, dp(4), 0, 0);
        period.addView(duration);
        summary.addView(period);
        card.addView(summary);

        View chart = new EarningsChart(context);
        chart.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        chart.setContentDescription(get(R.string.cocoon_chart_action, get(R.string.cocoon_chart_description)));
        chart.setOnClickListener(view -> open(ACTIVITY));
        LinearLayout.LayoutParams chartPosition = new LinearLayout.LayoutParams(-1, reference(112));
        chartPosition.topMargin = reference(16);
        card.addView(chart, chartPosition);
        return card;
    }

    private void connectionSteps(int current) {
        int[] labels = {R.string.cocoon_step_server, R.string.cocoon_step_worker, R.string.cocoon_wallet};
        LinearLayout steps = new LinearLayout(context);
        steps.setPadding(0, reference(8), 0, reference(8));
        for (int index = 0; index < labels.length; index++) {
            boolean selected = index == current;
            boolean completed = index < current;
            LinearLayout step = new LinearLayout(context);
            step.setGravity(Gravity.CENTER_VERTICAL);
            int foreground = selected ? ACCENT : completed ? POSITIVE : MUTED;
            TextView marker = cocoonText(completed ? "✓" : Integer.toString(index + 1), 12, foreground, 650);
            marker.setGravity(Gravity.CENTER);
            marker.setBackground(rounded(selected ? 0xff302942 : BACKGROUND, 14,
                    selected ? ACCENT : 0xff343746));
            marker.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            step.addView(marker, new LinearLayout.LayoutParams(reference(26), reference(26)));
            TextView label = cocoonText(get(labels[index]), 11, selected ? INK : MUTED, selected ? 650 : 400);
            label.setSelected(selected);
            if (selected || completed) {
                label.setContentDescription(get(selected ? R.string.cocoon_current_step : R.string.cocoon_completed_step,
                        get(labels[index])));
            }
            LinearLayout.LayoutParams labelPosition = new LinearLayout.LayoutParams(0, -2, 1);
            labelPosition.setMarginStart(reference(7));
            step.addView(label, labelPosition);
            steps.addView(step, new LinearLayout.LayoutParams(0, -2, 1));
        }
        body.addView(steps);
    }

    private GradientDrawable rounded(int fill, int radius, int border) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(radius));
        if (border != Color.TRANSPARENT) {
            shape.setStroke(dp(1), border);
        }
        return shape;
    }

    private static final class EarningsChart extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Shader[] gradients = new Shader[SAMPLE_EARNINGS.length];

        EarningsChart(Context context) {
            super(context);
            setFocusable(true);
        }

        @Override
        protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            for (int index = 0; index < gradients.length; index++) {
                float top = barTop(height, index);
                gradients[index] = new LinearGradient(0, top, 0, height,
                        0xffb294f3, 0xff7350c0, Shader.TileMode.CLAMP);
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float spacing = getWidth() / (float) SAMPLE_EARNINGS.length;
            float gap = Math.min(4 * getResources().getDisplayMetrics().density, spacing / 2);
            float radius = Math.min(3 * getResources().getDisplayMetrics().density, (spacing - gap) / 2);
            float bottom = getHeight();
            for (int index = 0; index < SAMPLE_EARNINGS.length; index++) {
                float left = spacing * index + gap / 2;
                paint.setShader(gradients[index]);
                canvas.drawRoundRect(left, barTop(bottom, index), left + spacing - gap, bottom, radius, radius, paint);
            }
        }

        private float barTop(float height, int index) {
            return height * (100 - SAMPLE_EARNINGS[index]) / 100;
        }
    }

    private boolean main() {
        CocoonSession.Page page = session.page();
        return page == INTRO || page == OVERVIEW || page == NODES || page == PAYOUTS || page == SETTINGS;
    }

    private void menu(View anchor) {
        String[] options = {get(R.string.cocoon_my_nodes), get(R.string.cocoon_connect), get(R.string.cocoon_about)};
        int[] icons = {R.drawable.cocoon_database, dev.enodia.spaces.ui.R.drawable.dashboard_icon_plus,
                R.drawable.space_ui_info};
        ConceptPopup.choose(context, anchor, "Cocoon", options, icons, null, -1, which -> {
            if (which == 0) {
                tab(OVERVIEW);
            } else if (which == 1) {
                connect();
            } else {
                tab(INTRO);
            }
        });
    }

    private void connect() {
        session.startConnection(get(R.string.cocoon_default_server, session.nodes.size() + 1));
        render.run();
    }

    private void open(CocoonSession.Page page) {
        session.open(page);
        render.run();
    }

    private void tab(CocoonSession.Page page) {
        session.tab(page);
        render.run();
    }

    private View secondaryHeader() {
        FrameLayout header = new FrameLayout(context);
        int actionSize = reference(54);
        ImageView goBack = cocoonGlyph(R.drawable.identity_ic_back, 0xff99d6e8);
        goBack.setPadding(reference(14), reference(14), reference(14), reference(14));
        goBack.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        goBack.setContentDescription(get(R.string.cocoon_back));
        goBack.setFocusable(true);
        goBack.setOnClickListener(view -> back.run());
        FrameLayout.LayoutParams backPosition = new FrameLayout.LayoutParams(actionSize, actionSize,
                Gravity.START | Gravity.CENTER_VERTICAL);
        backPosition.setMarginStart(reference(8));
        header.addView(goBack, backPosition);
        TextView caption = cocoonText(screenTitle(), 18, INK, 700);
        caption.setGravity(Gravity.CENTER);
        caption.setSingleLine();
        caption.setEllipsize(android.text.TextUtils.TruncateAt.END);
        FrameLayout.LayoutParams captionPosition = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        captionPosition.setMargins(actionSize, 0, actionSize, 0);
        header.addView(caption, captionPosition);
        return header;
    }

    private String screenTitle() {
        switch (session.page()) {
            case HELP: return get(R.string.cocoon_help);
            case NODE: return session.selected == null ? get(R.string.cocoon_nodes) : name(session.selected);
            case WALLET: return get(R.string.cocoon_wallet);
            case WORKER_DETAILS: return get(R.string.cocoon_step_worker);
            case REQUIREMENTS: return get(R.string.cocoon_requirements_short);
            case NAME:
            case WORKER_SETUP:
            case WALLET_SETUP: return get(R.string.cocoon_connect);
            case ACTIVITY: return get(R.string.cocoon_activity_short);
            case RENAME: return get(R.string.cocoon_rename);
            case REMOVE: return get(R.string.cocoon_remove);
            case SUCCESS: return get(R.string.cocoon_connected);
            default: return "Cocoon";
        }
    }

    private View navigationBar() {
        LinearLayout nav = new LinearLayout(context);
        nav.setPadding(reference(6), reference(6), reference(6), reference(6));
        nav.setBackground(rounded(0xff191c1f, 19, 0x157e898f));
        navigation(nav, R.string.cocoon_home, R.drawable.space_ui_home, OVERVIEW);
        navigation(nav, R.string.cocoon_nodes, R.drawable.cocoon_database, NODES);
        navigation(nav, R.string.cocoon_payouts, R.drawable.cocoon_briefcase, PAYOUTS);
        navigation(nav, R.string.cocoon_settings, R.drawable.cocoon_settings, SETTINGS);
        return nav;
    }

    private void navigation(LinearLayout nav, int label, int icon, CocoonSession.Page page) {
        boolean selected = session.page() == page;
        int color = selected ? ACCENT : MUTED;
        LinearLayout target = column();
        target.setGravity(Gravity.CENTER);
        target.addView(cocoonGlyph(icon, color), new LinearLayout.LayoutParams(reference(23), reference(23)));
        TextView title = cocoonText(get(label), 10, color, 500);
        title.setGravity(Gravity.CENTER);
        put(target, title, 4);
        touch(target, selected ? 0x15ad8dea : Color.TRANSPARENT, 14);
        target.setSelected(selected);
        target.setContentDescription(get(label));
        target.setFocusable(true);
        target.setOnClickListener(view -> tab(page));
        nav.addView(target, new LinearLayout.LayoutParams(0, reference(49), 1f));
    }

    private void edit(int caption, String value, int submit, int icon, boolean hardware,
                      java.util.function.Consumer<String> save) {
        body.setFocusableInTouchMode(true);
        LinearLayout form = panel();
        TextView label = cocoonText(get(caption), 13, INK, 650);
        EditText field = new EditText(context);
        field.setId(View.generateViewId());
        label.setLabelFor(field.getId());
        form.addView(label);
        field.setSingleLine(true);
        field.setTextColor(INK);
        field.setHintTextColor(MUTED);
        field.setTextSize(LiveMetrics.projected(14));
        field.setTypeface(ConceptTypography.weight(displayTypeface, 450));
        field.setIncludeFontPadding(false);
        field.setBackground(rounded(BACKGROUND, 10, LINE));
        field.setPadding(reference(13), reference(9), reference(13), reference(9));
        field.setMinHeight(reference(48));
        field.setHint(hardware ? R.string.cocoon_server_hint : R.string.cocoon_node_name);
        field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(60)});
        field.setText(value);
        field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        field.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                session.draft = s.toString();
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        put(form, field, 7);
        if (hardware) {
            LinearLayout tag = new LinearLayout(context);
            tag.setGravity(Gravity.CENTER_VERTICAL);
            tag.addView(cocoonGlyph(R.drawable.space_ui_layers, MUTED),
                    new LinearLayout.LayoutParams(reference(18), reference(18)));
            LinearLayout.LayoutParams captionPosition = new LinearLayout.LayoutParams(-2, -2);
            captionPosition.setMarginStart(reference(8));
            tag.addView(cocoonText("NVIDIA H100 · Intel TDX", 12, MUTED, 500), captionPosition);
            put(form, tag, 16);
        }
        add(form);
        action(submit, icon, true, () -> {
            String name = field.getText().toString().trim();
            if (name.isEmpty()) {
                field.setError(get(R.string.cocoon_name_required));
                field.requestFocus();
            } else {
                save.accept(name);
            }
        });
    }

    private void heading(int title, int subtitle) {
        heading(get(title), subtitle);
    }

    private void heading(String title, int subtitle) {
        LinearLayout copy = column();
        copy.setPadding(reference(2), reference(12), reference(2), reference(2));
        TextView label = cocoonText(title, 23, INK, 750);
        label.setLetterSpacing(-.5f / 23f);
        copy.addView(label);
        if (subtitle != 0) {
            put(copy, paragraph(get(subtitle)), 8);
        }
        body.addView(copy);
    }

    private TextView paragraph(String value) {
        TextView text = cocoonText(value, 13, MUTED, 400);
        LiveMetrics.lineHeight(text, 1.65f);
        return text;
    }

    private void section(int caption) {
        body.addView(cocoonText(get(caption), 20, INK, 700));
    }

    private LinearLayout panel() {
        LinearLayout panel = column();
        panel.setPadding(reference(18), reference(12), reference(18), reference(12));
        GradientDrawable glass = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xff24272b, 0xff191c1f});
        glass.setCornerRadius(reference(22));
        glass.setStroke(Math.max(1, reference(1)), LINE);
        panel.setBackground(glass);
        return panel;
    }

    private void add(View child) {
        put(body, child, 15);
    }

    private void put(LinearLayout parent, View child, int top) {
        LinearLayout.LayoutParams placement = new LinearLayout.LayoutParams(-1, -2);
        placement.topMargin = reference(top);
        parent.addView(child, placement);
    }

    private LinearLayout linePanel(int icon, int title, int hint, Runnable click) {
        LinearLayout card = panel();
        card.addView(line(icon, get(title), get(hint), null, click));
        return card;
    }

    private LinearLayout line(int icon, String title, String hint, View trailing, Runnable click) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(reference(64));
        row.setPadding(0, reference(11), 0, reference(11));
        ImageView mark = cocoonGlyph(icon, MUTED);
        mark.setPadding(reference(5), reference(6), reference(5), reference(6));
        row.addView(mark, new LinearLayout.LayoutParams(reference(33), reference(36)));
        LinearLayout copy = column();
        copy.addView(cocoonText(title, 13, INK, 650));
        put(copy, cocoonText(hint, 11, MUTED, 400), 3);
        LinearLayout.LayoutParams copyPosition = new LinearLayout.LayoutParams(0, -2, 1f);
        copyPosition.setMarginStart(reference(11));
        copyPosition.setMarginEnd(reference(11));
        row.addView(copy, copyPosition);
        if (trailing != null) {
            if (trailing.getLayoutParams() == null) {
                trailing.setLayoutParams(new LinearLayout.LayoutParams(-2, -2));
            }
            row.addView(trailing);
        }
        if (click != null) {
            if (!(trailing instanceof FrameLayout)) {
                row.addView(cocoonGlyph(R.drawable.live_chevron, 0xff7e898f),
                        new LinearLayout.LayoutParams(reference(15), reference(15)));
            }
            touch(row, Color.TRANSPARENT, 10);
            row.setFocusable(true);
            row.setOnClickListener(view -> click.run());
        }
        return row;
    }

    private void touch(View view, int fill, int radius) {
        GradientDrawable base = rounded(fill, radius, Color.TRANSPARENT);
        GradientDrawable mask = rounded(Color.WHITE, radius, Color.TRANSPARENT);
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x2ce8ecee), base, mask));
    }

    private void separated(LinearLayout panel, View next) {
        if (panel.getChildCount() > 0) {
            rule(panel);
        }
        panel.addView(next);
    }

    private void rule(LinearLayout parent) {
        View divider = new View(context);
        divider.setBackgroundColor(LINE);
        parent.addView(divider, new LinearLayout.LayoutParams(-1, Math.max(1, reference(.5f))));
    }

    private View statusDot(boolean paused) {
        View dot = new View(context);
        int size = reference(7);
        dot.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        dot.setBackground(rounded(paused ? MUTED : POSITIVE, 5, Color.TRANSPARENT));
        dot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return dot;
    }

    private LinearLayout summary(int icon, String name, String description, int descriptionColor) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView mark = cocoonGlyph(icon, 0xff99d6e8);
        mark.setPadding(reference(13), reference(13), reference(13), reference(13));
        mark.setBackground(rounded(0x1a99d6e8, 12, Color.TRANSPARENT));
        row.addView(mark, new LinearLayout.LayoutParams(reference(52), reference(52)));
        LinearLayout copy = column();
        copy.addView(cocoonText(name, 20, INK, 700));
        put(copy, cocoonText(description, 11, descriptionColor, 500), 5);
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(0, -2, 1f);
        position.setMarginStart(reference(14));
        row.addView(copy, position);
        return row;
    }

    private void facts(LinearLayout parent, int key, String value, int top) {
        LinearLayout fact = column();
        rule(fact);
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, reference(13), 0, reference(13));
        row.addView(cocoonText(get(key), 12, MUTED, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView displayed = cocoonText(value, 12, INK, 550);
        displayed.setGravity(Gravity.END);
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-2, -2);
        position.setMarginStart(reference(16));
        row.addView(displayed, position);
        fact.addView(row);
        put(parent, fact, top);
    }

    private LinearLayout instructions(int firstTitle, int firstBody, int secondTitle, int secondBody,
                                      int thirdTitle, int thirdBody) {
        LinearLayout panel = panel();
        instruction(panel, 1, firstTitle, firstBody);
        instruction(panel, 2, secondTitle, secondBody);
        instruction(panel, 3, thirdTitle, thirdBody);
        return panel;
    }

    private void instruction(LinearLayout panel, int order, int title, int description) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.TOP);
        TextView marker = cocoonText(Integer.toString(order), 12, 0xff99d6e8, 700);
        marker.setGravity(Gravity.CENTER);
        marker.setBackground(rounded(0x1a99d6e8, 11, Color.TRANSPARENT));
        row.addView(marker, new LinearLayout.LayoutParams(reference(28), reference(28)));
        LinearLayout copy = column();
        copy.addView(cocoonText(get(title), 13, INK, 700));
        put(copy, paragraph(get(description)), 3);
        LinearLayout.LayoutParams textPosition = new LinearLayout.LayoutParams(0, -2, 1f);
        textPosition.setMarginStart(reference(12));
        row.addView(copy, textPosition);
        put(panel, row, order == 1 ? 5 : 15);
    }

    private View requirement(String title, int details) {
        return line(R.drawable.space_ui_check, title, get(details), null, null);
    }

    private void action(int label, int icon, boolean primary, Runnable click) {
        add(actionButton(label, icon, primary, click));
    }

    private LinearLayout actionButton(int label, int icon, boolean primary, Runnable click) {
        LinearLayout button = introductionAction(label, icon, false, 14,
                primary ? Color.WHITE : INK, click);
        button.setMinimumHeight(reference(48));
        if (primary) {
            GradientDrawable brand = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[] {0xffb18af7, 0xff7750e5});
            brand.setCornerRadius(reference(16));
            brand.setStroke(Math.max(1, reference(1)), 0x38ceb8ff);
            button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x36ffffff), brand, null));
        } else {
            touch(button, 0xff25292d, 11);
        }
        return button;
    }

    private String name(CocoonSession.Node node) {
        return node.name != null ? node.name : get(R.string.cocoon_default_server, node.location);
    }

    private String location(CocoonSession.Node node) {
        return get(node.location == 1 ? R.string.cocoon_amsterdam
                : node.location == 2 ? R.string.cocoon_frankfurt : R.string.cocoon_my_server);
    }

    private String status(CocoonSession.Node node) {
        return get(node.paused ? R.string.cocoon_paused : R.string.cocoon_running);
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private String get(int id, Object... values) {
        return values.length == 0 ? context.getString(id) : context.getString(id, values);
    }

    private int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}

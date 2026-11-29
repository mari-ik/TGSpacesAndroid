package dev.enodia.spaces.demo;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.enodia.spaces.demo.ProfileSession.ReplyBots;
import dev.enodia.spaces.demo.ProfileSession.ReplyBots.Mode;

/** Configuration of fixture auto-replies. No chat integration or service is started here. */
final class ReplyBotFlow {
    private static final int BACKGROUND = 0xff111315;
    private static final int SURFACE = 0xff191c1f;
    private static final int TEXT = 0xffe8ecee;
    private static final int MUTED = 0xffa4acb1;
    private static final int ACCENT = 0xff99d6e8;

    private final Context context;
    private final MessagingData messages;
    private final ReplyBots state;
    private final Runnable render;
    private final Runnable back;

    ReplyBotFlow(Context context, MessagingData messages, ReplyBots state, Runnable render, Runnable back) {
        this.context = context;
        this.messages = messages;
        this.state = state;
        this.render = render;
        this.back = back;
    }

    View view() {
        LinearLayout root = column();
        root.setBackgroundColor(BACKGROUND);
        root.addView(header(), space(0));

        ScrollView scroll = new ScrollView(context);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout body = column();
        body.setPadding(dp(16), dp(12), dp(16), dp(20));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));
        body.addView(text(R.string.reply_bots_busy, 23, TEXT, true), space(0));
        body.addView(text(R.string.reply_bots_description, 14, MUTED, false), space(7));

        boolean connected = state.mode() != Mode.DISCONNECTED;
        boolean paused = state.mode() == Mode.PAUSED;
        if (connected) {
            body.addView(text(paused ? R.string.reply_bots_status_paused : R.string.reply_bots_status_enabled,
                    14, ACCENT, true), space(9));
        }

        LinearLayout bot = panel();
        bot.addView(text(R.string.reply_bots_bot, 13, MUTED, false), space(0));
        bot.addView(text(R.string.reply_bots_responder, 16, TEXT, true), space(5));
        body.addView(bot, space(16));

        TextView error = text(R.string.reply_bots_choose_chat, 14, 0xfff8a5a9, false);
        error.setVisibility(state.needsChat() ? View.VISIBLE : View.GONE);
        error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);

        LinearLayout scope = panel();
        scope.addView(text(R.string.reply_bots_scope, 16, TEXT, true), space(0));
        Set<String> eligibleChatIds = new LinkedHashSet<>();
        for (MessagingData.Thread chat : directChats()) {
            eligibleChatIds.add(chat.id);
            CheckBox item = new CheckBox(context);
            item.setText(chat.mark.name);
            item.setTextColor(TEXT);
            item.setMinHeight(dp(48));
            item.setChecked(state.selected(chat.id));
            item.setOnCheckedChangeListener((button, checked) -> {
                state.select(chat.id, checked);
                error.setVisibility(state.needsChat() ? View.VISIBLE : View.GONE);
            });
            scope.addView(item, space(2));
        }
        body.addView(scope, space(12));
        body.addView(text(R.string.reply_bots_context_note, 13, MUTED, false), space(12));
        body.addView(error, space(8));
        body.addView(button(connected ? R.string.reply_bots_save : R.string.reply_bots_enable, true, () -> {
            state.save(eligibleChatIds);
            if (state.needsChat()) {
                error.setVisibility(View.VISIBLE);
                error.post(() -> scroll.smoothScrollTo(0, error.getBottom()));
            } else {
                render.run();
            }
        }), space(12));
        if (connected) {
            body.addView(button(paused ? R.string.reply_bots_resume : R.string.reply_bots_pause, false, () -> {
                state.togglePause();
                render.run();
            }), space(5));
            body.addView(button(R.string.reply_bots_disconnect, false, () -> {
                state.disconnect();
                render.run();
            }), space(3));
        }
        return root;
    }

    private List<MessagingData.Thread> directChats() {
        List<MessagingData.Thread> result = new ArrayList<>();
        for (MessagingData.Thread thread : messages.threads()) {
            if (thread.kind == MessagingData.Kind.DIRECT) {
                result.add(thread);
            }
        }
        result.sort(Comparator.comparing((MessagingData.Thread thread) -> thread.pinned).reversed()
                .thenComparing(Comparator.comparingLong((MessagingData.Thread thread) -> thread.order).reversed()));
        return result;
    }

    private LinearLayout header() {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), 0, dp(12), 0);
        Button arrow = button(R.string.identity_profile_back, false, back);
        boolean rtl = context.getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        arrow.setText(rtl ? "›" : "‹");
        arrow.setTextSize(26);
        arrow.setContentDescription(context.getString(R.string.identity_profile_back));
        row.addView(arrow, new LinearLayout.LayoutParams(dp(48), dp(48)));
        row.addView(text(R.string.reply_bots_title, 19, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    private LinearLayout panel() {
        LinearLayout view = column();
        view.setPadding(dp(13), dp(11), dp(13), dp(10));
        view.setBackground(rounded(SURFACE));
        return view;
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(context);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private Button button(int label, boolean primary, Runnable action) {
        Button view = new Button(context);
        view.setText(label);
        view.setAllCaps(false);
        view.setMinHeight(dp(48));
        view.setTextColor(primary ? 0xff102226 : ACCENT);
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x2effffff),
                rounded(primary ? ACCENT : Color.TRANSPARENT), rounded(Color.WHITE)));
        view.setOnClickListener(clicked -> action.run());
        return view;
    }

    private TextView text(int label, int size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(label);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return view;
    }

    private GradientDrawable rounded(int color) {
        GradientDrawable view = new GradientDrawable();
        view.setColor(color);
        view.setCornerRadius(dp(13));
        return view;
    }

    private LinearLayout.LayoutParams space(int top) {
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, -2);
        layout.topMargin = dp(top);
        return layout;
    }

    private int dp(int size) {
        return Math.round(size * context.getResources().getDisplayMetrics().density);
    }
}

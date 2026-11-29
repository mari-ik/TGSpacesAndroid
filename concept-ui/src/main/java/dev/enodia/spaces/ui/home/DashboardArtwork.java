package dev.enodia.spaces.ui.home;

import android.content.Context;
import android.graphics.drawable.Drawable;

import dev.enodia.spaces.ui.R;

/** Shapes from the approved dashboard and navigation glyphs. */
final class DashboardArtwork {
    static Drawable icon(Context context, String key, int color) {
        int resource = resource(key == null ? "" : key);
        if (resource == 0) {
            return new HomeIcon(context, key, color);
        }
        Drawable icon = context.getDrawable(resource).mutate();
        if (!"fragment".equals(key)) {
            icon.setTint(color);
        }
        return icon;
    }

    private static int resource(String key) {
        switch (key) {
            case "home": return R.drawable.dashboard_icon_home;
            case "shorts": return R.drawable.dashboard_icon_shorts;
            case "chat": return R.drawable.dashboard_icon_chat;
            case "users": return R.drawable.dashboard_icon_users;
            case "layers": return R.drawable.dashboard_icon_layers;
            case "bookmark": return R.drawable.dashboard_icon_bookmark;
            case "bot": return R.drawable.dashboard_icon_bot;
            case "send": return R.drawable.dashboard_icon_send;
            case "sparkle": return R.drawable.dashboard_icon_sparkle;
            case "lock": return R.drawable.dashboard_icon_lock;
            case "download": return R.drawable.dashboard_icon_download;
            case "edit": return R.drawable.dashboard_icon_edit;
            case "star": return R.drawable.dashboard_icon_star;
            case "gift": return R.drawable.dashboard_icon_gift;
            case "ton": return R.drawable.dashboard_icon_ton;
            case "fragment": return R.drawable.dashboard_icon_fragment;
            case "grid": return R.drawable.dashboard_icon_grid;
            case "briefcase": return R.drawable.dashboard_icon_briefcase;
            case "more": return R.drawable.dashboard_icon_more;
            case "plus": return R.drawable.dashboard_icon_plus;
            case "arrow": return R.drawable.dashboard_icon_arrow;
            case "sliders": return R.drawable.dashboard_icon_sliders;
            default: return 0;
        }
    }

    private DashboardArtwork() {}
}

package dev.enodia.spaces.demo;

import android.graphics.Color;

final class ProfilePalette {
    static final int BACKGROUND = 0xff111315;
    static final int SURFACE = 0xff191c1f;
    static final int PRIMARY = 0xffe8ecee;
    static final int SECONDARY = 0xffa4acb1;
    static final int ACCENT = 0xff99d6e8;
    static final int ACCENT_STRONG = 0xff377d91;
    static final int GLASS = 0xff15191b;
    static final int PROFILE_GLASS = 0x85191c1f;
    static final int PROFILE_MENU_GLASS = 0x80191c1f;
    static final int PROFILE_KIND_GLASS = 0x1a99d6e8;

    final boolean tinted;
    final int accent;
    final int icon;
    final int subtle;
    final int background;
    final int surface;
    final int glass;
    final int cover;
    final int control;
    final int border;

    ProfilePalette(int tint) {
        tinted = tint != 0;
        accent = tinted ? tint : ACCENT;
        icon = tinted ? blend(PRIMARY, tint, .55f) : PRIMARY;
        subtle = tinted ? blend(SECONDARY, tint, .38f) : SECONDARY;
        background = tinted ? blend(BACKGROUND, tint, .09f) : BACKGROUND;
        surface = tinted ? blend(SURFACE, tint, .19f) : SURFACE;
        glass = tinted ? blend(GLASS, tint, .25f) : GLASS;
        cover = tinted ? blend(BACKGROUND, tint, .47f) : 0xff243138;
        control = tinted ? blend(0xff191d23, tint, .31f) : blend(GLASS, ACCENT, .11f);
        border = tinted ? blend(SURFACE, tint, .37f) : 0;
    }

    static int blend(int base, int tint, float amount) {
        int r = Math.round(Color.red(base) * (1 - amount) + Color.red(tint) * amount);
        int g = Math.round(Color.green(base) * (1 - amount) + Color.green(tint) * amount);
        int b = Math.round(Color.blue(base) * (1 - amount) + Color.blue(tint) * amount);
        return Color.rgb(r, g, b);
    }

}

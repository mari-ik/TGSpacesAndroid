package dev.enodia.spaces.ui.style;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Build;

/** Typography for shared native surfaces with a platform fallback in the client. */
public final class ConceptTypography {
    private ConceptTypography() {}

    public static Typeface family(Context context) {
        int font = context.getResources().getIdentifier("manrope", "font", context.getPackageName());
        return font != 0 && Build.VERSION.SDK_INT >= 26
                ? context.getResources().getFont(font) : Typeface.DEFAULT;
    }

    public static Typeface weight(Typeface family, int weight) {
        if (Build.VERSION.SDK_INT >= 28) {
            return Typeface.create(family, weight, false);
        }
        return Typeface.create(family, weight >= 600 ? Typeface.BOLD : Typeface.NORMAL);
    }
}

package dev.enodia.spaces.ui.gifts;

public final class ShowcaseTheme {
    public final int surfaceColor;
    public final int textColor;
    public final int secondaryTextColor;
    public final int rippleColor;
    public final int outlineColor;

    public ShowcaseTheme(int surfaceColor, int textColor, int secondaryTextColor,
                         int rippleColor, int outlineColor) {
        this.surfaceColor = surfaceColor;
        this.textColor = textColor;
        this.secondaryTextColor = secondaryTextColor;
        this.rippleColor = rippleColor;
        this.outlineColor = outlineColor;
    }

    public static ShowcaseTheme dark() {
        return new ShowcaseTheme(0xff191c1f, 0xffe8ecee, 0xffa4acb1, 0x20ffffff, 0x1ae0ebf0);
    }

    public static ShowcaseTheme light() {
        return new ShowcaseTheme(0xfff1f3f5, 0xff18212a, 0xff647381, 0x18000000, 0x14000000);
    }
}

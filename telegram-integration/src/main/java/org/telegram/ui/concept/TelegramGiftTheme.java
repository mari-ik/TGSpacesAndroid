package org.telegram.ui.concept;

import dev.enodia.spaces.ui.gifts.ShowcaseTheme;

import org.telegram.ui.ActionBar.Theme;

public final class TelegramGiftTheme {
    private TelegramGiftTheme() {
    }

    public static ShowcaseTheme from(Theme.ResourcesProvider provider) {
        return new ShowcaseTheme(
                Theme.getColor(Theme.key_windowBackgroundWhite, provider),
                Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, provider),
                Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, provider),
                Theme.getColor(Theme.key_listSelector, provider),
                Theme.getColor(Theme.key_divider, provider)
        );
    }
}

package dev.enodia.spaces.ui.identity;

import java.util.Objects;

/** Picture and display labels shared by profiles, chat headers and contact rows. */
public final class IdentityPresentation {
    public final String name;
    public final String photo;
    public final String nameGift;
    public final String avatarGift;
    public final String emojiStatus;
    public final int tint;

    public IdentityPresentation(String name, String photo, String nameGift, String avatarGift,
                                String emojiStatus, int tint) {
        this.name = Objects.requireNonNull(name);
        this.photo = Objects.requireNonNull(photo);
        this.nameGift = Objects.requireNonNull(nameGift);
        this.avatarGift = Objects.requireNonNull(avatarGift);
        this.emojiStatus = Objects.requireNonNull(emojiStatus);
        this.tint = tint;
    }

    public IdentityPresentation withName(String editedName) {
        return new IdentityPresentation(editedName, photo, nameGift, avatarGift, emojiStatus, tint);
    }

    public IdentityPresentation withGifts(String editedNameGift, String editedAvatarGift) {
        return new IdentityPresentation(name, photo, editedNameGift, editedAvatarGift, emojiStatus, tint);
    }
}

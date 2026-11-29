package dev.enodia.spaces.ui.identity;

import org.junit.Test;

import static org.junit.Assert.*;

public class IdentityPresentationTest {
    @Test
    public void renamingPreservesGiftAndStatusIdentityAcrossSurfaces() {
        IdentityPresentation original = new IdentityPresentation("Name", "photo", "name-gift", "avatar-gift", "status", 12);
        IdentityPresentation renamed = original.withName("New name");

        assertEquals("New name", renamed.name);
        assertEquals("photo", renamed.photo);
        assertEquals("name-gift", renamed.nameGift);
        assertEquals("avatar-gift", renamed.avatarGift);
        assertEquals("status", renamed.emojiStatus);
        assertEquals(12, renamed.tint);
        assertEquals("Name", original.name);
    }

    @Test
    public void giftDecorationDoesNotReplaceEmojiStatusOrProfileDetails() {
        IdentityPresentation original = new IdentityPresentation("Name", "photo", "", "", "status", 12);
        IdentityPresentation decorated = original.withGifts("name-gift", "avatar-gift");
        IdentityPresentation hidden = decorated.withGifts("", "");

        assertEquals("status", decorated.emojiStatus);
        assertEquals(original.name, hidden.name);
        assertEquals(original.photo, hidden.photo);
        assertEquals(original.emojiStatus, hidden.emojiStatus);
        assertEquals(original.tint, hidden.tint);
        assertEquals("name-gift", decorated.nameGift);
        assertEquals("avatar-gift", decorated.avatarGift);
        assertEquals("", hidden.nameGift);
        assertEquals("", hidden.avatarGift);
    }
}

package dev.enodia.spaces.demo;

import org.junit.Test;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import dev.enodia.spaces.ui.gifts.GiftScreens.Placement;
import dev.enodia.spaces.ui.identity.IdentityPresentation;

import static org.junit.Assert.*;

public class ProfileSessionTest {
    @Test
    public void editingSubprofilePreservesUnrelatedDetailsAndUpdatedArtwork() throws Exception {
        JSONObject source = new JSONObject().put("language", "en")
                .put("profiles", new JSONArray().put(ModelFixtures.profileJson("personal", true, false, false, "personal"))
                        .put(ModelFixtures.profileJson("work", true, true, false, "work")))
                .put("spaces", new JSONArray()).put("posts", new JSONArray()).put("gifts", new JSONArray());
        IdentityData data = IdentityData.fromJson(source, "en", null);
        IdentityData.Profile profile = data.profile("work");
        ProfileSession session = new ProfileSession();
        session.edit(profile, new ProfileSession.Fields("Original", "Role", "Status", "About", "City",
                "work_handle", "old-photo", "https://example.com", Arrays.asList("Art", "Books")));
        session.startSubprofileDraft(data, profile);
        session.subprofileDraft.name = "  Updated name  ";
        session.subprofileDraft.occupation = "  New role  ";
        session.subprofileDraft.status = "  New status  ";
        session.subprofileDraft.photo = "new-photo";
        session.saveSubprofile(data);

        ProfileSession.Fields result = session.fields(profile);
        assertEquals("Updated name", result.name);
        assertEquals("New role", result.occupation);
        assertEquals("New status", result.bio);
        assertEquals("About", result.about);
        assertEquals("City", result.city);
        assertEquals("work_handle", result.username);
        assertEquals("https://example.com", result.website);
        assertEquals(Arrays.asList("Art", "Books"), result.interests);
        assertEquals("new-photo", result.photo);
        assertEquals("new-photo", session.presentation(profile).photo);
        assertNull(session.subprofileDraft);
    }

    @Test
    public void contactPrivacyRequiresBothSavedContactAndMatchingProfileContext() throws Exception {
        IdentityData.Privacy privacy = new IdentityData.Privacy(IdentityData.Audience.CONTACTS,
                Collections.singleton("work"), true, true, true, false, true);

        assertFalse(privacy.permits(null));
        assertFalse(privacy.permits(ModelFixtures.profile("stranger", false, false, false, "work")));
        assertFalse(privacy.permits(ModelFixtures.profile("friend", false, false, true, "personal")));
        assertTrue(privacy.permits(ModelFixtures.profile("colleague", false, false, true, "work", "personal")));
    }

    @Test
    public void privacyAudienceAndContextCopiesAreIndependent() throws Exception {
        HashSet<String> contexts = new HashSet<>(Collections.singleton("work"));
        IdentityData.Privacy contacts = new IdentityData.Privacy(IdentityData.Audience.CONTACTS,
                contexts, true, true, true, false, true);
        contexts.clear();

        assertTrue(contacts.permits(ModelFixtures.profile("colleague", false, false, true, "work")));
        assertFalse(new IdentityData.Privacy(IdentityData.Audience.NOBODY, Collections.singleton("work"),
                true, true, true, true, true).permits(ModelFixtures.profile("friend", false, false, true, "work")));
        assertTrue(new IdentityData.Privacy(IdentityData.Audience.EVERYONE, Collections.emptySet(),
                true, true, true, true, true).permits(null));
    }

    @Test
    public void hidingGiftsRemovesBothDecorationsWithoutRemovingStatus() throws Exception {
        IdentityData.Profile profile = ModelFixtures.profile("personal", true, false, false, "personal");
        ProfileSession session = new ProfileSession();
        session.setPrivacy(profile, new IdentityData.Privacy(IdentityData.Audience.EVERYONE,
                Collections.emptySet(), true, true, true, true, false));

        IdentityPresentation appearance = session.presentation(profile);
        assertEquals("", appearance.nameGift);
        assertEquals("", appearance.avatarGift);
        assertEquals("status-art", appearance.emojiStatus);
        assertEquals("name-art", profile.presentation.nameGift);
        assertEquals("avatar-art", profile.presentation.avatarGift);
    }

    @Test
    public void avatarNameAndShowcasePlacementsAreIndependent() throws Exception {
        IdentityData.Profile profile = ModelFixtures.profile("personal", true, false, false, "personal");
        IdentityData.Gift first = ModelFixtures.gift("first", profile.id, false);
        IdentityData.Gift second = ModelFixtures.gift("second", profile.id, true);
        List<IdentityData.Gift> owned = Arrays.asList(first, second);
        ProfileSession session = new ProfileSession();
        session.setGiftPlacement(profile, owned, first, Placement.AVATAR, true);
        session.setGiftPlacement(profile, owned, second, Placement.NAME, true);
        session.setGiftPlacement(profile, owned, first, Placement.SHOWCASE, true);
        session.setGiftPlacement(profile, owned, first, Placement.SHOWCASE, false);

        assertFalse(session.onShowcase(first));
        assertEquals("first", session.giftId(profile, Placement.AVATAR));
        assertEquals("second", session.giftId(profile, Placement.NAME));
        assertEquals("first-art", session.presentation(profile).avatarGift);
        assertEquals("second-art", session.presentation(profile).nameGift);
        session.preview(profile.id);
        assertFalse(session.canSeeGift(profile, first, false));
        assertTrue(session.canSeeGift(profile, first, true));
    }

    @Test
    public void removingOldAvatarGiftCannotClearItsReplacement() throws Exception {
        IdentityData.Profile profile = ModelFixtures.profile("personal", true, false, false, "personal");
        IdentityData.Gift first = ModelFixtures.gift("first", profile.id, true);
        IdentityData.Gift second = ModelFixtures.gift("second", profile.id, true);
        List<IdentityData.Gift> owned = Arrays.asList(first, second);
        ProfileSession session = new ProfileSession();
        session.setGiftPlacement(profile, owned, first, Placement.AVATAR, true);
        session.setGiftPlacement(profile, owned, second, Placement.AVATAR, true);
        session.setGiftPlacement(profile, owned, first, Placement.AVATAR, false);

        assertEquals("second", session.giftId(profile, Placement.AVATAR));
        session.setGiftPlacement(profile, owned, second, Placement.AVATAR, false);
        assertEquals("", session.presentation(profile).avatarGift);
    }

    @Test
    public void giftsCannotBeManagedFromGuestOrAnotherOwnersCollection() throws Exception {
        IdentityData.Profile profile = ModelFixtures.profile("personal", true, false, false, "personal");
        IdentityData.Gift owned = ModelFixtures.gift("owned", profile.id, true);
        IdentityData.Gift foreign = ModelFixtures.gift("foreign", "other", true);
        ProfileSession session = new ProfileSession();
        assertThrows(IllegalArgumentException.class, () -> session.setGiftPlacement(profile,
                Arrays.asList(owned, foreign), foreign, Placement.NAME, true));
        assertThrows(IllegalArgumentException.class, () -> session.setGiftPlacement(profile,
                Collections.emptyList(), owned, Placement.NAME, true));
        session.preview(profile.id);
        assertFalse(session.canManageGifts(profile));
        assertThrows(IllegalArgumentException.class, () -> session.setGiftPlacement(profile,
                Collections.singletonList(owned), owned, Placement.AVATAR, true));
        session.closePreview();
        assertTrue(session.canManageGifts(profile));
    }

    @Test
    public void wallDraftCannotBePublishedTwiceOrForTheWrongActiveProfile() {
        ProfileSession session = new ProfileSession();
        ProfileSession.WallDraft stale = session.beginWallNote("personal");
        stale.text = "First";
        ProfileSession.WallDraft current = session.beginWallNote("work");
        current.text = "  Work note  ";

        assertFalse(session.publishWallNote(stale));
        assertTrue(session.publishWallNote(current));
        assertFalse(session.publishWallNote(current));
        assertTrue(session.wallNotes("personal").isEmpty());
        assertEquals("Work note", session.wallNotes("work").get(0).text);
    }

    @Test
    public void autoReplyConfigurationCannotCommitAnEmptyOrIneligibleSelection() {
        ProfileSession.ReplyBots bot = new ProfileSession.ReplyBots();
        bot.begin();
        bot.select("unknown", true);
        bot.save(Collections.singleton("work"));
        assertEquals(ProfileSession.ReplyBots.Mode.DISCONNECTED, bot.mode());
        assertTrue(bot.needsChat());
        bot.select("work", true);
        bot.save(Collections.singleton("work"));
        assertEquals(ProfileSession.ReplyBots.Mode.ENABLED, bot.mode());
        bot.togglePause();
        assertEquals(ProfileSession.ReplyBots.Mode.PAUSED, bot.mode());
        bot.begin();
        assertTrue(bot.selected("work"));
        assertFalse(bot.selected("unknown"));
        bot.disconnect();
        assertEquals(ProfileSession.ReplyBots.Mode.DISCONNECTED, bot.mode());
        assertFalse(bot.selected("work"));
    }

    @Test
    public void mainProfileDraftCopiesAndNormalizesEditableValues() {
        List<String> interests = new ArrayList<>(Collections.singletonList("Art"));
        ProfileSession.Fields original = new ProfileSession.Fields(" Name ", " Work ", " Bio ", " About ",
                " City ", " @demo ", "photo", " https://example.com ", interests);
        interests.clear();
        ProfileSession.MainProfileDraft draft = new ProfileSession.MainProfileDraft(original);
        draft.interests.add("Books");
        ProfileSession.Fields result = draft.fields();

        assertEquals("Name", result.name);
        assertEquals("demo", result.username);
        assertEquals("https://example.com", result.website);
        assertEquals(Arrays.asList("Art", "Books"), result.interests);
        assertEquals(Collections.singletonList("Art"), original.interests);
        assertThrows(UnsupportedOperationException.class, () -> result.interests.clear());
    }
}

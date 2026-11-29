package dev.enodia.spaces.demo;

import java.util.ArrayList;
import java.util.List;

final class DemoState {
    String language = "ru";
    String informationCard;
    String sharedSpaceId;
    HomeSession home;
    final CocoonSession cocoon = new CocoonSession();
    final ReadingSession reading = new ReadingSession();
    final List<PublicationDraft> publishedPosts = new ArrayList<>();
    PublicationDraft publicationDraft;
    final SavedSession saved = new SavedSession();
    final ProfileSession profiles = new ProfileSession();
    final SpaceSession spaces = new SpaceSession();
    final SpaceGiftSession spaceGifts = new SpaceGiftSession();
    final OrbitSession orbit = new OrbitSession();
    final MessagingSession messaging = new MessagingSession();
    String messagingContext = "personal";
    String focusMessage;
}

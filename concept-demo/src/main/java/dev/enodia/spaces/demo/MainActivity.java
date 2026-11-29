package dev.enodia.spaces.demo;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.AbsListView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import dev.enodia.spaces.ui.home.HomeViews;
import dev.enodia.spaces.ui.home.MainTabs;
import dev.enodia.spaces.ui.menu.ConceptPopup;
import dev.enodia.spaces.ui.messaging.MessagingViews;

public final class MainActivity extends Activity implements DemoNavigation.Host, HomeFlow.Host, ReadingFlow.Host, ProfileFlow.Host, SpaceFlow.Host, MessagingFlow.Host, OrbitFlow.Host, ProfileGiftFlow.Host, SpaceGiftFlow.Host {
    private static final int BACKGROUND = 0xff111315;
    private static final int SPACE_ARTWORK = 3716;

    private DemoState state;
    private HomeData homeData;
    private FeedData feedData;
    private IdentityData identities;
    private SpaceData spaces;
    private SpaceGiftData spaceGiftData;
    private MessagingData messages;
    private PublicationController publications;
    private Dialog currentDialog;
    private Consumer<Bitmap> spaceArtwork;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
        }
        Object retained = getLastNonConfigurationInstance();
        state = retained instanceof DemoState ? (DemoState) retained : new DemoState();
        loadHome();
        renderDestination();
        if (Build.VERSION.SDK_INT >= 30) {
            View decor = getWindow().getDecorView();
            decor.post(() -> {
                WindowInsetsController controller = decor.getWindowInsetsController();
                if (controller != null) {
                    controller.setSystemBarsAppearance(0, WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
                }
            });
        }
        if (state.informationCard != null) {
            showInformationCard(state.informationCard, null);
        } else if (state.sharedSpaceId != null) {
            shareSpace(state.sharedSpaceId);
        } else if (state.reading.photo != null) {
            showPhoto(state.reading.photo.title, state.reading.photo.resourceKey);
        } else if (state.reading.preview() != null) {
            String postId = state.reading.preview();
            state.reading.preview(null);
            previewDiscussion(postId);
        } else if (state.messaging.storyId != null) {
            openChatStory(state.messaging.storyId, state.messaging.spaceStory);
        }
    }

    @Override
    public Object onRetainNonConfigurationInstance() {
        return state;
    }

    @Override
    protected void onDestroy() {
        if (currentDialog != null) {
            currentDialog.setOnDismissListener(null);
            currentDialog.dismiss();
            currentDialog = null;
        }
        super.onDestroy();
    }

    private void loadHome() {
        homeData = HomeData.load(this, state.language);
        feedData = FeedData.load(this, state.language);
        spaceGiftData = SpaceGiftData.load(this, state.language);
        identities = IdentityData.load(this, state.language, spaceGiftData);
        spaces = SpaceData.load(this, state.language);
        state.spaces.restoreEdits(spaces);
        messages = MessagingData.load(this, state.language);
        publications = new PublicationController(state, feedData, identities, spaces);
        if (!state.publishedPosts.isEmpty()) {
            Context context = localizedContext();
            for (int index = 0; index < state.publishedPosts.size(); index++) {
                publications.registerPublication(context, state.publishedPosts.get(index), index);
            }
        }
        if (state.home == null) {
            state.home = new HomeSession(homeData.initiallyInstalled, homeData.preconfiguredAssistants,
                    homeData.requestAllowance);
            state.home.selectCategory(homeData.defaultKind);
            for (HomeData.Tile shortcut : homeData.shortcuts) {
                state.home.shortcuts.add(shortcut.id);
            }
        }
    }

    private void renderDestination() {
        Context context = localizedContext();
        HomeSession.Destination destination = state.home.current();
        while (!canRestore(destination, context) && state.home.back()) {
            if (destination.page == HomeSession.Page.CHAT) {
                state.focusMessage = null;
            }
            destination = state.home.current();
        }
        if (destination.page == HomeSession.Page.COCOON) {
            CocoonFlow flow = new CocoonFlow(context, state.cocoon, this::renderDestination,
                    this::back, this::closeCocoon);
            showScreen(context, flow.view());
            return;
        }
        switch (destination.page) {
            case GIFT_CATALOG:
                showScreen(context, spaceGifts(context).catalog(destination.id, this::openTelegramGiftCatalog));
                return;
            case PROFILE_GIFTS:
                showScreen(context, profileGifts(context).gallery(destination.id));
                return;
            case PROFILE_GIFT:
                String[] profileGift = destination.id.split(":", 2);
                showGiftDetail(context, profileGifts(context).detail(profileGift[0], profileGift[1]));
                return;
            case SPACE_GIFTS:
                String[] spaceGift = destination.id.split(":", 3);
                View spaceGiftScreen = spaceGifts(context).view(spaceGift[0], spaceGift[1],
                        spaceGift.length > 2 ? spaceGift[2] : "");
                if ("detail".equals(spaceGift[1])) {
                    showGiftDetail(context, spaceGiftScreen);
                } else {
                    showScreen(context, spaceGiftScreen);
                }
                return;
            case PROFILE:
                showScreen(context, new ProfileFlow(context, identities, state.profiles, this).view(destination.id));
                return;
            case SPACES:
                showScreen(context, spaces(context).view(destination.id));
                return;
            case SETTINGS:
                showScreen(context, new ProfileFlow(context, identities, state.profiles, this).settings());
                return;
            case REPLY_BOTS:
                showScreen(context, new ReplyBotFlow(context, messages, state.profiles.replyBots,
                        this::renderDestination, this::back).view());
                return;
            case SPACE_ASSISTANT:
                showScreen(context, orbit(context).view(destination.id));
                return;
            case CHATS:
                showScreen(context, messaging(context).chats());
                return;
            case CONTACTS:
                showScreen(context, messaging(context).contacts());
                return;
            case CHAT:
                showScreen(context, messaging(context).conversation(destination.id, state.focusMessage));
                return;
            case LIVE:
                showScreen(context, reading(context).live());
                return;
            case LIVE_FOCUS:
                showScreen(context, reading(context).liveFocus());
                return;
            case POST:
                showScreen(context, reading(context).post(destination.id));
                return;
            case ARTICLE:
                showScreen(context, reading(context).article(destination.id));
                return;
            case DISCUSSION:
                showScreen(context, reading(context).discussion(destination.id));
                return;
            case COMPOSE_PUBLICATION:
                showScreen(context, new PublicationEditorFlow(context, state.publicationDraft, publications.publicationSources(),
                        this::back, this::publishPublication).view());
                return;
            case SAVED:
                showScreen(context, reading(context).saved());
                return;
            case CUSTOMIZE:
                HomeFlow dashboard = new HomeFlow(context, homeData, state.home, this);
                showScreen(context, dashboard.customizedHome(mainTabs(context, HomeSession.Page.HOME)));
                return;
            default:
                HomeFlow flow = new HomeFlow(context, homeData, state.home, this);
                showScreen(context, flow.view());
        }
    }

    private void showGiftDetail(Context context, View viewer) {
        HomeSession.Destination origin = state.home.previous();
        View preceding;
        switch (origin.page) {
            case PROFILE:
                preceding = new ProfileFlow(context, identities, state.profiles, this).view(origin.id);
                break;
            case PROFILE_GIFTS:
                preceding = profileGifts(context).gallery(origin.id);
                break;
            case SPACES:
                preceding = spaces(context).view(origin.id);
                break;
            case SPACE_GIFTS:
                String[] parts = origin.id.split(":", 3);
                preceding = spaceGifts(context).view(parts[0], parts[1], parts.length == 3 ? parts[2] : "");
                break;
            case CHATS:
                preceding = messaging(context).chats();
                break;
            case CONTACTS:
                preceding = messaging(context).contacts();
                break;
            case HOME:
            case MARKET:
            case LISTING:
            case ASSISTANT_CONNECTION:
            case ASSISTANT_CHAT:
                preceding = new HomeFlow(context, homeData, state.home, this).view(origin);
                break;
            default:
                preceding = new View(context);
                break;
        }
        LinearLayout backdrop = new LinearLayout(context);
        backdrop.setOrientation(LinearLayout.VERTICAL);
        backdrop.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        backdrop.addView(preceding, new LinearLayout.LayoutParams(-1, 0, 1));
        if (origin.page == HomeSession.Page.CHATS || origin.page == HomeSession.Page.CONTACTS
                || origin.page == HomeSession.Page.HOME || origin.page == HomeSession.Page.SPACES
                || origin.page == HomeSession.Page.PROFILE && "self".equals(origin.id)) {
            backdrop.addView(mainTabs(context, origin.page), new LinearLayout.LayoutParams(-1, -2));
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            float blur = 2.5f * context.getResources().getDisplayMetrics().density;
            backdrop.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(blur, blur,
                    android.graphics.Shader.TileMode.CLAMP));
        }
        FrameLayout layer = new FrameLayout(context);
        layer.addView(backdrop, new FrameLayout.LayoutParams(-1, -1));
        layer.addView(viewer, new FrameLayout.LayoutParams(-1, -1));
        showScreen(context, layer);
    }

    private boolean canRestore(HomeSession.Destination destination, Context context) {
        switch (destination.page) {
            case CHAT:
                return messaging(context).canOpenConversation(destination.id);
            case POST:
            case ARTICLE:
            case DISCUSSION:
                return canOpenPublication(feedData.post(destination.id));
            case COMPOSE_PUBLICATION:
                return state.publicationDraft != null;
            case SPACE_ASSISTANT:
                return orbit(context).available(destination.id);
            default:
                return true;
        }
    }

    private void openTelegramGiftCatalog(boolean forSelf) {
        Uri link = Uri.parse(forSelf ? "tg://settings/send-gift/self" : "tg://settings/send-gift");
        String[] clients = {"org.telegram.messenger", "org.telegram.messenger.web"};
        for (String client : clients) {
            Intent intent = new Intent(Intent.ACTION_VIEW, link).setPackage(client);
            try {
                startActivity(intent);
                return;
            } catch (ActivityNotFoundException | SecurityException unavailable) {
                // Try the other official distribution.
            }
        }
        Context context = localizedContext();
        ConceptPopup.information(context, null, context.getString(R.string.telegram_gift_catalog_title),
                context.getString(R.string.telegram_gift_catalog_unavailable),
                dev.enodia.spaces.ui.R.drawable.dashboard_icon_gift, 0xffaa648e, 0xff654563,
                context.getString(R.string.close));
    }

    private ProfileGiftFlow profileGifts(Context context) {
        return new ProfileGiftFlow(context, identities, state.profiles, this);
    }

    private SpaceGiftFlow spaceGifts(Context context) {
        return new SpaceGiftFlow(context, spaceGiftData, state.spaceGifts, spaces, state.spaces, this);
    }

    @Override
    public View gifts(String spaceId) {
        return spaceGifts(localizedContext()).showcase(spaceId);
    }

    @Override
    public View brandGifts(String spaceId) {
        return spaceGifts(localizedContext()).brandPreview(spaceId);
    }

    @Override
    public dev.enodia.spaces.ui.identity.IdentityPresentation spaceIdentity(String spaceId) {
        return spaceGifts(localizedContext()).identity(spaceId);
    }

    @Override
    public boolean claimSpaceGift(String giftId, String productId) {
        return state.profiles.claimGift("personal", giftId, productId);
    }

    @Override
    public void replace(String route) {
        state.home.back();
        open(route);
    }

    @Override
    public SpaceFlow.RoomPreview roomPreview(SpaceData.Space space, SpaceData.Room room) {
        MessagingData.Thread conversation = messages.thread(room.id);
        if (conversation == null || !space.id.equals(conversation.spaceId)) {
            return new SpaceFlow.RoomPreview(room, room.unread, room.order, "", room.summary, false);
        }
        MessagingViews.Message latest = state.messaging.latestMessage(conversation);
        String text = room.summary;
        if (latest != null) {
            if (!latest.text.isEmpty()) {
                text = latest.text;
            } else if (!latest.title.isEmpty()) {
                text = latest.title;
            }
        }
        return new SpaceFlow.RoomPreview(room, state.messaging.unread(conversation),
                state.messaging.lastActivity(conversation),
                latest == null ? "" : latest.sender, text, latest != null && latest.own);
    }

    @Override
    public void shareSpace(String spaceId) {
        if (currentDialog != null && currentDialog.isShowing()) {
            return;
        }
        Dialog preview = spaces(localizedContext()).sharePreview(spaceId);
        if (preview == null) {
            state.sharedSpaceId = null;
            return;
        }
        currentDialog = preview;
        state.sharedSpaceId = spaceId;
        preview.setOnDismissListener(dialog -> {
            if (currentDialog == preview) {
                currentDialog = null;
                state.sharedSpaceId = null;
            }
        });
        preview.show();
    }

    @Override
    public void pickSpaceArtwork(Consumer<Bitmap> selection) {
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        picker.addCategory(Intent.CATEGORY_OPENABLE);
        picker.setType("image/*");
        picker.putExtra(Intent.EXTRA_LOCAL_ONLY, true);
        spaceArtwork = selection;
        try {
            startActivityForResult(picker, SPACE_ARTWORK);
        } catch (ActivityNotFoundException unavailable) {
            spaceArtwork = null;
            android.widget.Toast.makeText(this, R.string.spaces_edit_image_error,
                    android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != SPACE_ARTWORK) {
            return;
        }
        Consumer<Bitmap> selection = spaceArtwork;
        spaceArtwork = null;
        if (result != RESULT_OK || data == null || data.getData() == null || selection == null) {
            return;
        }
        Bitmap image = decodeSpaceArtwork(data.getData());
        if (image != null) {
            selection.accept(image);
        } else {
            android.widget.Toast.makeText(this, R.string.spaces_edit_image_error,
                    android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private Bitmap decodeSpaceArtwork(Uri source) {
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            try (InputStream stream = getContentResolver().openInputStream(source)) {
                BitmapFactory.decodeStream(stream, null, options);
            }
            if (options.outWidth <= 0 || options.outHeight <= 0) {
                return null;
            }
            options.inJustDecodeBounds = false;
            options.inSampleSize = 1;
            while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > 1200) {
                options.inSampleSize *= 2;
            }
            try (InputStream stream = getContentResolver().openInputStream(source)) {
                return BitmapFactory.decodeStream(stream, null, options);
            }
        } catch (IOException | SecurityException unavailable) {
            return null;
        }
    }

    @Override
    public SpaceFlow.ParticipantProfile participantProfile(String profileId) {
        IdentityData.Profile profile = state.profiles.profile(identities, profileId);
        return new SpaceFlow.ParticipantProfile(profile.id, state.profiles.presentation(profile),
                state.profiles.fields(profile).occupation, messages.contact(profile.id).online);
    }

    private SpaceFlow spaces(Context context) {
        return new SpaceFlow(context, this, spaces, state.spaces, this);
    }

    private OrbitFlow orbit(Context context) {
        return new OrbitFlow(context, spaces, state.spaces, state.orbit, this);
    }

    @Override
    public void openConversations(String spaceId) {
        state.spaces.detail(spaces.space(spaceId)).tab = SpaceSession.Tab.CONVERSATIONS;
        open("space:" + spaceId);
    }

    @Override
    public void openMembers(String spaceId) {
        SpaceSession.Detail detail = state.spaces.detail(spaces.space(spaceId));
        if (detail.tab != SpaceSession.Tab.PEOPLE) {
            detail.participantsReturnTab = detail.tab;
        }
        detail.participantsOpenedFromHeader = false;
        detail.tab = SpaceSession.Tab.PEOPLE;
        open("space:" + spaceId);
    }

    @Override
    public void openMaterial(String spaceId, String materialId) {
        spaces(localizedContext()).openMaterial(spaceId, materialId);
    }

    @Override
    public View spaceCommunicationAppBar() {
        return messaging(localizedContext()).communicationAppBar(true);
    }

    @Override
    public View spaceStories() {
        return messaging(localizedContext()).spaceAvatarStrip();
    }

    @Override
    public boolean canViewSpaceStory(String id) {
        SpaceData.Space space = spaces.findSpace(id);
        return space != null && state.spaces.isMember(space);
    }

    @Override
    public void openChatStory(String id, boolean space) {
        if (currentDialog != null && currentDialog.isShowing()) {
            return;
        }
        Dialog story = messaging(localizedContext()).storyViewer(id, space);
        if (story == null) {
            state.messaging.storyId = null;
            return;
        }
        currentDialog = story;
        story.setOnDismissListener(dialog -> {
            if (currentDialog == story) {
                currentDialog = null;
                state.messaging.storyId = null;
                if (!isFinishing() && !isDestroyed()) {
                    renderDestination();
                }
            }
        });
        story.show();
    }

    private MessagingFlow messaging(Context context) {
        return new MessagingFlow(context, messages, state.messaging, identities, state.profiles, this);
    }

    @Override
    public String contextId() {
        return state.messagingContext;
    }

    @Override
    public void selectContext(String profileId) {
        if (!state.messagingContext.equals(profileId)) {
            onOwnedProfileSelected(profileId);
            if (!state.profiles.selectedId.equals(profileId)) {
                state.profiles.closePreview();
                state.profiles.select(profileId);
            }
        }
        renderDestination();
    }

    @Override
    public void onOwnedProfileSelected(String profileId) {
        if (!state.messagingContext.equals(profileId)) {
            state.messagingContext = profileId;
            state.messaging.folder = MessagingSession.Folder.ALL;
            state.messaging.mainOnly = false;
            state.messaging.spaces.clear();
            state.messaging.rememberOffset("chats", 0);
        }
    }

    @Override
    public void openConversation(String id) {
        openMessage(id, null);
    }

    @Override
    public void openMessage(String conversationId, String messageId) {
        if (messaging(localizedContext()).canOpenConversation(conversationId)) {
            state.focusMessage = messageId;
            state.home.open(HomeSession.Page.CHAT, conversationId);
            renderDestination();
        }
    }

    @Override
    public void openProfile(String id) {
        open("profile:" + id);
    }

    @Override
    public void openSpaces() {
        open("spaces");
    }

    @Override
    public void switchCommunicationTab(boolean spaces) {
        HomeSession.Destination current = state.home.current();
        HomeSession.Page target = spaces ? HomeSession.Page.SPACES : HomeSession.Page.CHATS;
        if (current.id.isEmpty() && current.page == target) {
            return;
        }
        if (current.page == HomeSession.Page.CHATS || current.page == HomeSession.Page.SPACES && current.id.isEmpty()) {
            state.home.replace(target, "");
            renderDestination();
        } else {
            open(spaces ? "spaces" : "chats");
        }
    }

    @Override
    public void openConversationSpace(String id) {
        open("space:" + id);
    }

    @Override
    public void saveMessage(View anchor, String conversationId, String title,
                            dev.enodia.spaces.ui.messaging.MessagingViews.Message message) {
        reading(localizedContext()).save(anchor, new SavedSession.Reference(SavedSession.Source.CHAT,
                conversationId, message.id), title, message.text);
    }

    @Override
    public void sentLocalMessage(String spaceId, String roomId) {
        state.spaces.recordLocalMessage(spaces.space(spaceId), roomId);
    }

    @Override
    public boolean canAccessRoom(String spaceId, String roomId, boolean memberOnly) {
        SpaceData.Space space = spaces.findSpace(spaceId);
        if (space == null || ((!space.isPublic || memberOnly) && !state.spaces.isMember(space))) {
            return false;
        }
        for (SpaceData.Room room : space.rooms) {
            if (room.id.equals(roomId)) {
                return state.spaces.canRead(space, room);
            }
        }
        return false;
    }

    @Override
    public dev.enodia.spaces.ui.messaging.ChatAppearance.Palette chatPalette(String spaceId) {
        SpaceData.Space space = spaces.findSpace(spaceId);
        return dev.enodia.spaces.ui.messaging.ChatAppearance.Palette.fromKey(space == null ? "sand" : space.chatPalette);
    }

    @Override
    public boolean spaceConversationVisible(String spaceId, String conversationId, boolean initial) {
        SpaceData.Space space = spaces.space(spaceId);
        for (SpaceData.Room room : space.rooms) {
            if (room.id.equals(conversationId)) {
                return state.spaces.isFollowed(space, room);
            }
        }
        return initial;
    }

    @Override
    public void toggleSpaceConversationFollowing(String spaceId, String conversationId) {
        SpaceData.Space space = spaces.findSpace(spaceId);
        if (space != null) {
            state.spaces.toggleRoomFollowing(space, conversationId);
        }
    }

    @Override
    public boolean openPost(String id) {
        if (!canOpenPublication(feedData.post(id))) {
            return false;
        }
        open("post:" + id);
        return true;
    }

    @Override
    public boolean isOwnPublication(FeedData.Post post) {
        return publications.isOwnPublication(post);
    }

    @Override
    public boolean canShowPublication(FeedData.Post post) {
        return canOpenPublication(post);
    }

    @Override
    public boolean canParticipate(FeedData.Post post) {
        return publications.canParticipate(post);
    }

    @Override
    public View publicationCard(String id) {
        return reading(localizedContext()).publicationCard(id, false);
    }

    @Override
    public List<String> authoredWallPosts(String profileId, boolean owner) {
        return publications.authoredPosts("profile", profileId, owner);
    }

    @Override
    public List<String> authoredSpacePosts(String spaceId) {
        return publications.authoredPosts("space", spaceId, true);
    }

    private void publishPublication(PublicationDraft.Source source) {
        Context context = localizedContext();
        if (publications.publish(context, source)) {
            renderDestination();
            android.widget.Toast.makeText(context, R.string.compose_published, android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public View publicationActions(String id) {
        return reading(localizedContext()).publicationActions(id);
    }

    @Override
    public void previewDiscussion(String postId) {
        if (!canOpenPublication(feedData.post(postId)) || currentDialog != null && currentDialog.isShowing()) {
            return;
        }
        ViewGroup contentRoot = findViewById(android.R.id.content);
        View openingScreen = contentRoot.getChildAt(0);
        state.reading.preview(postId);
        Dialog preview = reading(localizedContext()).discussionPreview(postId);
        currentDialog = preview;
        preview.setOnDismissListener(dialog -> {
            if (currentDialog == preview) {
                currentDialog = null;
                state.reading.preview(null);
                if (!isFinishing() && !isDestroyed() && contentRoot.getChildAt(0) == openingScreen) {
                    renderDestination();
                }
            }
        });
        preview.show();
    }

    private boolean canOpenPublication(FeedData.Post post) {
        return publications.canOpenPublication(post);
    }

    @Override
    public void showPhoto(String title, String key) {
        if (currentDialog != null && currentDialog.isShowing()) {
            return;
        }
        Dialog preview = reading(localizedContext()).photoPreview(title, key);
        currentDialog = preview;
        state.reading.photo = new ReadingSession.PhotoPreview(title, key);
        preview.setOnDismissListener(dialog -> {
            if (currentDialog == preview) {
                currentDialog = null;
                state.reading.photo = null;
            }
        });
        preview.show();
    }

    @Override
    public void openPublicationSource(FeedData.Post post) {
        if (!canOpenPublication(post)) {
            return;
        }
        if ("space".equals(post.sourceKind)) {
            SpaceData.Space space = spaces.space(post.sourceId);
            state.spaces.detail(space).tab = SpaceSession.Tab.FEED;
            open("space:" + space.id);
        } else if ("profile".equals(post.sourceKind)) {
            state.profiles.sections.put(post.sourceId, ProfileSession.Section.WALL);
            open("profile:" + post.sourceId);
        } else {
            open("post:" + post.id);
            return;
        }
        View root = findViewById(android.R.id.content);
        View actions = root.findViewWithTag("publication-actions:" + post.id);
        if (actions != null && actions.getParent() instanceof View) {
            View card = (View) actions.getParent();
            card.post(() -> card.requestRectangleOnScreen(new android.graphics.Rect(
                    0, 0, card.getWidth(), card.getHeight()), true));
        }
    }

    @Override
    public dev.enodia.spaces.ui.identity.IdentityPresentation publicationIdentity(String kind, String id) {
        try {
            if ("space".equals(kind)) {
                return spaceGifts(localizedContext()).identity(id);
            }
            return state.profiles.presentation(identities.profile(id));
        } catch (IllegalArgumentException unknownDemoProfile) {
            return null;
        }
    }

    @Override
    public String commentAuthorName() {
        return state.profiles.presentation(identities.profile("personal")).name;
    }

    @Override
    public boolean supportsPublicationForwarding() {
        return true;
    }

    @Override
    public void forwardPublication(FeedData.Post post) {
        messaging(localizedContext()).forwardPublication(post);
    }

    private ReadingFlow reading(Context context) {
        return new ReadingFlow(context, feedData, state.reading, state.saved, this);
    }

    private Context localizedContext() {
        Configuration configuration = new Configuration();
        configuration.setLocale(Locale.forLanguageTag(state.language));
        android.view.ContextThemeWrapper context = new android.view.ContextThemeWrapper(this, R.style.DemoTheme);
        context.applyOverrideConfiguration(configuration);
        return context;
    }

    @Override
    public void render() {
        renderDestination();
    }

    private void switchLanguage(String language) {
        if (language.equals(state.language)) {
            return;
        }
        state.language = language;
        state.home.tag = "";
        loadHome();
        renderDestination();
    }

    @Override
    public void open(String route) {
        new DemoNavigation(state, this).open(route);
    }

    @Override
    public void openContactConversation(String id) {
        messaging(localizedContext()).openContactConversation(id);
    }

    @Override
    public boolean openAssistant(String id) {
        if (id.startsWith("space:")) {
            String spaceId = id.substring("space:".length());
            if (orbit(localizedContext()).available(spaceId)) {
                state.home.open(HomeSession.Page.SPACE_ASSISTANT, spaceId);
                return true;
            }
        }
        if ("personal".equals(id)) {
            new HomeFlow(localizedContext(), homeData, state.home, this).openPersonalAssistant();
            return true;
        }
        return false;
    }

    @Override
    public boolean beginPublication(String id) {
        return publications.beginPublication(id);
    }

    @Override
    public boolean canOpenPublication(String id) {
        return canOpenPublication(feedData.post(id));
    }

    @Override
    public void showRouteInformation(String route) {
        showInformationCard(route, null);
    }

    @Override
    public void showRouteMenu(String id) {
        if ("assistant".equals(id) && state.home.current().page == HomeSession.Page.ASSISTANT_CHAT) {
            showAssistantMenu(null);
        } else {
            showNavigationMenu(null);
        }
    }

    @Override
    public List<dev.enodia.spaces.ui.home.HomeViews.ShortcutGroup> shortcutGroups() {
        Context context = localizedContext();
        List<dev.enodia.spaces.ui.home.HomeViews.Tile> basics = new ArrayList<>();
        for (HomeData.Tile item : homeData.shortcuts) {
            if ("updates".equals(item.id)) {
                MessagingData.Thread updates = messages.thread("design-feedback");
                basics.add(new dev.enodia.spaces.ui.home.HomeViews.Tile(item.id, item.title,
                        item.subtitle, item.artwork, updates == null ? 0 : state.messaging.unread(updates)));
            } else if (!item.id.startsWith("chat:")) {
                basics.add(item.view());
            }
        }
        List<String> systemOrder = Arrays.asList("saved", "updates", "assistant", "spaces");
        basics.sort(Comparator.comparingInt(tile -> {
            int position = systemOrder.indexOf(tile.id);
            return position >= 0 ? position : systemOrder.size();
        }));
        List<dev.enodia.spaces.ui.home.HomeViews.Tile> chats = new ArrayList<>();
        for (MessagingData.Thread thread : messages.threads()) {
            if (thread.spaceId.isEmpty() || spaceConversationVisible(thread.spaceId, thread.id, thread.initiallyVisible)) {
                String subtitle = thread.spaceName.isEmpty() ? context.getString(R.string.shortcut_direct) : thread.spaceName;
                chats.add(new dev.enodia.spaces.ui.home.HomeViews.Tile("chat:" + thread.id,
                        thread.mark.name, subtitle, thread.mark.photo.isEmpty() ? "chat" : thread.mark.photo,
                        state.messaging.unread(thread)));
            }
        }
        List<dev.enodia.spaces.ui.home.HomeViews.Tile> spaceTiles = new ArrayList<>();
        for (SpaceData.Space space : spaces.all()) {
            if (space.isPublic || state.spaces.isMember(space)) {
                spaceTiles.add(shortcut("space:" + space.id, space.name, context.getString(R.string.shortcut_space), space.logo));
            }
        }
        List<dev.enodia.spaces.ui.home.HomeViews.Tile> collections = new ArrayList<>();
        for (FeedData.Collection list : feedData.collections) {
            collections.add(shortcut("collection:" + list.id, state.saved.listName(list.id, list.name),
                    context.getString(R.string.shortcut_collection), list.image.isEmpty() ? "folder" : list.image));
        }
        for (SavedSession.UserList list : state.saved.createdLists()) {
            collections.add(shortcut("collection:" + list.id, list.name, context.getString(R.string.shortcut_collection), "folder"));
        }
        List<dev.enodia.spaces.ui.home.HomeViews.Tile> tools = new ArrayList<>();
        for (String kind : new String[] {"miniapps", "bots", "assistants"}) {
            for (HomeData.Listing listing : homeData.catalog(kind, "", "", true, state.home)) {
                int caption = "assistants".equals(kind) ? R.string.home_assistant
                        : "bots".equals(kind) ? R.string.shortcut_bot : R.string.shortcut_mini_app;
                tools.add(shortcut("tool:" + kind + ":" + listing.id, listing.title,
                        context.getString(caption), listing.artwork));
            }
        }
        return Arrays.asList(
                shortcutGroup(context, R.string.shortcut_basics, basics, true),
                shortcutGroup(context, R.string.shortcut_chats, chats, false),
                shortcutGroup(context, R.string.shortcut_spaces, spaceTiles, false),
                shortcutGroup(context, R.string.shortcut_lists, collections, false),
                shortcutGroup(context, R.string.home_my_extensions, tools, false));
    }

    private static dev.enodia.spaces.ui.home.HomeViews.Tile shortcut(String id, String title, String subtitle, String art) {
        return new dev.enodia.spaces.ui.home.HomeViews.Tile(id, title, subtitle, art);
    }

    private static dev.enodia.spaces.ui.home.HomeViews.ShortcutGroup shortcutGroup(
            Context context, int label, List<dev.enodia.spaces.ui.home.HomeViews.Tile> items, boolean expanded) {
        String title = label == R.string.shortcut_basics ? "" : context.getString(label);
        return new dev.enodia.spaces.ui.home.HomeViews.ShortcutGroup(label, title, items, expanded);
    }

    @Override
    public ProfileFlow.AssistantSummary personalAssistantSummary(Context context) {
        return new HomeFlow(context, homeData, state.home, this).personalAssistantSummary();
    }

    @Override
    public void choosePersonalAssistant() {
        new HomeFlow(localizedContext(), homeData, state.home, this).perform(HomeViews.ASSISTANT_CHOOSER, "");
    }

    private void showAssistantMenu(View anchor) {
        Context context = localizedContext();
        HomeFlow flow = new HomeFlow(context, homeData, state.home, this);
        List<String> labels = new ArrayList<>();
        List<Integer> icons = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        labels.add(context.getString(R.string.home_other_assistant));
        icons.add(R.drawable.space_ui_bot);
        actions.add(() -> flow.perform(HomeViews.ASSISTANT_CHOOSER, ""));
        if (!homeData.preconfiguredAssistants.contains(state.home.current().id)) {
            labels.add(context.getString(R.string.home_model_and_payment));
            icons.add(R.drawable.space_ui_sliders);
            actions.add(() -> flow.perform(HomeViews.MODEL_SETTINGS, ""));
        }
        labels.add(context.getString(R.string.reply_bots_open));
        icons.add(R.drawable.space_ui_chat);
        actions.add(() -> open("reply-bots"));
        ConceptPopup.choose(context, anchor, context.getString(R.string.home_assistant), labels.toArray(new String[0]),
                icons.stream().mapToInt(Integer::intValue).toArray(), null, -1, index -> actions.get(index).run());
    }

    @Override
    public void openDirectoryMenu() {
        openDirectoryMenu(null);
    }

    @Override
    public void openDirectoryMenu(View anchor) {
        showNavigationMenu(anchor);
    }

    @Override
    public void showHomeMenu(String destination, View anchor) {
        if ("assistant".equals(destination) && state.home.current().page == HomeSession.Page.ASSISTANT_CHAT) {
            showAssistantMenu(anchor);
        } else {
            showNavigationMenu(anchor);
        }
    }

    private void showDockMenu(View anchor, View screen) {
        Context context = localizedContext();
        boolean quiet = state.home.doNotDisturb;
        String[] labels = {context.getString(R.string.home_dock_settings),
                context.getString(R.string.reading_saved), context.getString(R.string.home_dock_dnd)};
        String[] states = {null, null, quiet ? null : context.getString(R.string.home_dock_off)};
        int[] icons = {R.drawable.space_ui_sliders, R.drawable.identity_ic_bookmark,
                quiet ? R.drawable.room_bell_off : R.drawable.room_bell};
        ConceptPopup.commands(context, anchor, screen, context.getString(R.string.home_home_menu),
                labels, icons, states, quiet ? 2 : -1, index -> {
                    if (index == 0) {
                        open("settings");
                    } else if (index == 1) {
                        open("saved");
                    } else {
                        state.home.doNotDisturb = !quiet;
                    }
                });
    }

    private void showNavigationMenu(View anchor) {
        Context context = localizedContext();
        String language = context.getString("ru".equals(state.language)
                ? R.string.home_language_russian : R.string.home_language_english);
        List<ConceptPopup.Action> items = Arrays.asList(
                new ConceptPopup.Action(context.getString(R.string.tab_contacts), R.drawable.space_ui_user,
                        () -> open("contacts")),
                new ConceptPopup.Action(context.getString(R.string.home_top_calls), R.drawable.identity_ic_phone, null),
                new ConceptPopup.Action(context.getString(R.string.home_top_group), null, R.drawable.space_ui_users,
                        true, null),
                new ConceptPopup.Action(context.getString(R.string.home_top_favorites), R.drawable.identity_ic_bookmark,
                        () -> open("saved")),
                new ConceptPopup.Action(context.getString(R.string.home_top_proxy),
                        context.getString(R.string.home_top_proxy_off), R.drawable.cocoon_shield, true, null),
                new ConceptPopup.Action(context.getString(R.string.home_language), language,
                        R.drawable.menu_globe, true, () -> showLanguageMenu(context, anchor)));
        ConceptPopup.actionMenu(context, anchor, context.getString(R.string.home_home_menu), items);
    }

    private void showLanguageMenu(Context context, View anchor) {
        String[] options = {context.getString(R.string.home_language_russian),
                context.getString(R.string.home_language_english)};
        ConceptPopup.choose(context, anchor, context.getString(R.string.home_language), options, null, null,
                "ru".equals(state.language) ? 0 : 1, index -> switchLanguage(index == 0 ? "ru" : "en"));
    }

    private void showScreen(Context context, View view) {
        FrameLayout frame = new FrameLayout(context);
        frame.setBackgroundColor(BACKGROUND);
        HomeSession.Destination destination = state.home.current();
        HomeSession.Page page = destination.page;
        boolean spacesShell = page == HomeSession.Page.SPACES && (destination.id.isEmpty()
                || state.spaces.detail(spaces.space(destination.id)).visibilityDraft == null);
        if (page == HomeSession.Page.HOME || page == HomeSession.Page.LIVE
                || page == HomeSession.Page.CHATS || page == HomeSession.Page.CONTACTS
                || page == HomeSession.Page.SAVED || spacesShell
                || (page == HomeSession.Page.SETTINGS
                && state.profiles.mainProfileDraft == null && state.profiles.subprofileDraft == null)
                || page == HomeSession.Page.MARKET || page == HomeSession.Page.LISTING
                || page == HomeSession.Page.FEATURE || page == HomeSession.Page.GIFT_CATALOG
                || showsBrandNavigation(destination)
                || (page == HomeSession.Page.PROFILE && "self".equals(state.home.current().id)
                && state.profiles.subprofileDraft == null && state.profiles.mainProfileDraft == null)) {
            addScreenWithTabs(frame, view, page);
        } else {
            frame.addView(view, new FrameLayout.LayoutParams(-1, -1));
            applyScreenInsets(frame, null);
        }
        setContentView(frame);
        frame.requestApplyInsets();
    }

    private void addScreenWithTabs(FrameLayout frame, View screen, HomeSession.Page page) {
        Context context = frame.getContext();
        // Chat and space directories put their floating actions beside the scrolling page.
        FrameLayout wrapper = screen instanceof FrameLayout
                && (page == HomeSession.Page.CHATS || page == HomeSession.Page.SPACES)
                ? (FrameLayout) screen : null;
        ViewGroup scroll = dockScroll(wrapper == null ? screen : wrapper.getChildAt(0));
        View dock = mainTabs(context, page, screen, scroll);
        if (scroll == null) {
            LinearLayout column = new LinearLayout(context);
            column.setOrientation(LinearLayout.VERTICAL);
            column.addView(screen, new LinearLayout.LayoutParams(-1, 0, 1));
            column.addView(dock, new LinearLayout.LayoutParams(-1, -2));
            frame.addView(column, new FrameLayout.LayoutParams(-1, -1));
            applyScreenInsets(frame, null);
            return;
        }

        scroll.setClipToPadding(false);
        int dockHeight = MainTabs.height(context);
        int bottomPadding = scroll.getPaddingBottom() + dockHeight;
        List<View> bottomActions = new ArrayList<>();
        List<Integer> actionMargins = new ArrayList<>();
        if (wrapper != null) {
            for (int index = 1; index < wrapper.getChildCount(); index++) {
                View child = wrapper.getChildAt(index);
                FrameLayout.LayoutParams position = (FrameLayout.LayoutParams) child.getLayoutParams();
                if ((position.gravity & Gravity.VERTICAL_GRAVITY_MASK) == Gravity.BOTTOM) {
                    bottomActions.add(child);
                    actionMargins.add(position.bottomMargin);
                }
            }
        }
        frame.addView(screen, new FrameLayout.LayoutParams(-1, -1));
        frame.addView(dock, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        IntConsumer updateFloatingActions = bottom -> {
            for (int index = 0; index < bottomActions.size(); index++) {
                setBottomMargin(bottomActions.get(index), actionMargins.get(index) + dockHeight + bottom);
            }
        };
        updateFloatingActions.accept(0);
        applyScreenInsets(frame, bottom -> {
            scroll.setPaddingRelative(scroll.getPaddingStart(), scroll.getPaddingTop(), scroll.getPaddingEnd(),
                    bottomPadding + bottom);
            setBottomMargin(dock, bottom);
            updateFloatingActions.accept(bottom);
        });
    }

    private static ViewGroup dockScroll(View screen) {
        if (screen instanceof LinearLayout) {
            LinearLayout column = (LinearLayout) screen;
            View last = column.getChildAt(column.getChildCount() - 1);
            if (column.getOrientation() == LinearLayout.VERTICAL
                    && (last instanceof ScrollView || last instanceof AbsListView)) {
                return (ViewGroup) last;
            }
        }
        return null;
    }

    private void applyScreenInsets(FrameLayout frame, IntConsumer overlayInset) {
        if (Build.VERSION.SDK_INT >= 29) {
            getWindow().setNavigationBarContrastEnforced(overlayInset == null);
        }
        frame.setOnApplyWindowInsetsListener((surface, insets) -> {
            int left;
            int top;
            int right;
            int bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                left = bars.left;
                top = bars.top;
                right = bars.right;
                bottom = bars.bottom;
            } else {
                left = insets.getSystemWindowInsetLeft();
                top = insets.getSystemWindowInsetTop();
                right = insets.getSystemWindowInsetRight();
                bottom = insets.getSystemWindowInsetBottom();
            }
            surface.setPadding(left, top, right, overlayInset == null ? bottom : 0);
            if (overlayInset != null) {
                overlayInset.accept(bottom);
            }
            return insets;
        });
    }

    private static void setBottomMargin(View view, int margin) {
        FrameLayout.LayoutParams position = (FrameLayout.LayoutParams) view.getLayoutParams();
        if (position.bottomMargin != margin) {
            position.bottomMargin = margin;
            view.setLayoutParams(position);
        }
    }

    private boolean showsBrandNavigation(HomeSession.Destination destination) {
        if (destination.page != HomeSession.Page.SPACE_GIFTS) {
            return false;
        }
        String[] fields = destination.id.split(":", 3);
        if (fields.length < 2) {
            return false;
        }
        return "brand".equals(fields[1]) || "product".equals(fields[1]) || "claim".equals(fields[1]);
    }

    private View mainTabs(Context context, HomeSession.Page page) {
        return mainTabs(context, page, null, null);
    }

    private View mainTabs(Context context, HomeSession.Page page, View screen, ViewGroup behind) {
        List<MainTabs.Tab> tabs = Arrays.asList(
                new MainTabs.Tab("home", context.getString(R.string.home_home_title), "home", 0),
                new MainTabs.Tab("chats", context.getString(R.string.tab_chats), "chat", 0),
                new MainTabs.Tab("live", context.getString(R.string.reading_live), "shorts", 0),
                new MainTabs.Tab("contacts", context.getString(R.string.tab_contacts), "users", 0),
                new MainTabs.Tab("profile", context.getString(R.string.tab_profile), "", R.drawable.avatar_lina),
                new MainTabs.Tab("menu", context.getString(R.string.home_home_menu), "more", 0, false));
        String selected = page.name().toLowerCase(Locale.ROOT);
        if (page == HomeSession.Page.SPACES) {
            selected = "chats";
        } else if (page == HomeSession.Page.SPACE_GIFTS || page == HomeSession.Page.MARKET
                || page == HomeSession.Page.LISTING || page == HomeSession.Page.FEATURE
                || page == HomeSession.Page.GIFT_CATALOG) {
            selected = "home";
        } else if (page == HomeSession.Page.SAVED) {
            selected = "profile";
        }
        return MainTabs.create(context, tabs, selected, behind, (route, anchor) -> {
            if ("menu".equals(route)) {
                showDockMenu(anchor, screen);
                return;
            }
            state.home.home();
            open(route);
        });
    }

    @Override
    public void showInformationCard(String key, View anchor) {
        String title;
        int text;
        int icon;
        int badgeStart;
        int badgeEnd;
        switch (key) {
            case "info:premium":
                title = "Telegram Premium";
                text = R.string.asset_premium_info;
                icon = dev.enodia.spaces.ui.R.drawable.dashboard_icon_sparkle;
                badgeStart = 0xffa379ee;
                badgeEnd = 0xff616de8;
                break;
            case "info:stars":
                title = "Telegram Stars";
                text = R.string.asset_stars_info;
                icon = dev.enodia.spaces.ui.R.drawable.dashboard_icon_star;
                badgeStart = 0xfff4c66a;
                badgeEnd = 0xffd98b40;
                break;
            case "info:fragment":
                title = "Fragment";
                text = R.string.asset_fragment_info;
                icon = dev.enodia.spaces.ui.R.drawable.dashboard_icon_fragment;
                badgeStart = 0xff445360;
                badgeEnd = 0xff273039;
                break;
            default:
                return;
        }
        if (currentDialog != null && currentDialog.isShowing()) {
            return;
        }
        Context context = localizedContext();
        state.informationCard = key;
        Dialog info = ConceptPopup.information(context, anchor, title, context.getString(text),
                icon, badgeStart, badgeEnd, context.getString(R.string.close));
        currentDialog = info;
        info.setOnDismissListener(dialog -> {
            if (currentDialog == info) {
                state.informationCard = null;
                currentDialog = null;
            }
        });
    }

    private void closeCocoon() {
        state.cocoon.resetNavigation();
        state.home.back();
        renderDestination();
    }

    @SuppressLint("GestureBackNavigation") // Legacy dispatch on Android 12L and earlier.
    @Override
    public void onBackPressed() {
        back();
    }

    @Override
    public void back() {
        if (currentDialog != null && currentDialog.isShowing()) {
            currentDialog.dismiss();
            return;
        }
        HomeSession.Destination destination = state.home.current();
        if (destination.page == HomeSession.Page.COMPOSE_PUBLICATION) {
            state.publicationDraft = null;
        }
        if (destination.page == HomeSession.Page.SPACES && !destination.id.isEmpty()
                && spaces(localizedContext()).back(destination.id)) {
            return;
        }
        if ((destination.page == HomeSession.Page.PROFILE || destination.page == HomeSession.Page.SETTINGS)
                && (state.profiles.cancelMainProfileDraft() || state.profiles.cancelSubprofileDraft())) {
            renderDestination();
            return;
        }
        if (destination.page == HomeSession.Page.PROFILE
                && state.profiles.backFromPreview()) {
            renderDestination();
            return;
        }
        if (destination.page == HomeSession.Page.COCOON) {
            if (state.cocoon.back()) {
                renderDestination();
            } else {
                closeCocoon();
            }
        } else if (state.home.back()) {
            renderDestination();
        } else {
            finishAfterTransition();
        }
    }

}

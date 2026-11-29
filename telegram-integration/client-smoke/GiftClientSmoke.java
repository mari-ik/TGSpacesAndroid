package org.telegram.ui.concept.test;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.Stars.StarsController;
import org.telegram.ui.concept.ConceptGiftFragment;
import org.telegram.ui.concept.ConceptPublicationFragment;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.FutureTask;
import java.util.function.Predicate;

public final class GiftClientSmoke extends Instrumentation {
    private static final String LAUNCH_ACTIVITY = "org.telegram.ui.LaunchActivity";
    private static final long FIXTURE_DIALOG_ID = 9_900_000_000_042L;
    private static final int CONCEPT_GIFT_SHOWCASE_ITEM = 49;
    private static final int FIXTURE_PUBLICATION_ID = 17;
    private static final String PUBLICATION_EXCERPT = "Offline fixture: a message from the reading club.";
    private static final String FIRST_GIFT = "Offline fixture: Amber Star";
    private static final String SECOND_GIFT = "Offline fixture: Silver Moon";
    private static final String HIDDEN_GIFT = "Offline fixture: Hidden gift";
    private final CountDownLatch launcherResumed = new CountDownLatch(1);
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile Activity launcher;

    @Override
    public void callActivityOnResume(Activity activity) {
        super.callActivityOnResume(activity);
        if (LAUNCH_ACTIVITY.equals(activity.getClass().getName())) {
            launcher = activity;
            launcherResumed.countDown();
        }
    }

    @Override
    public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        start();
    }

    @Override
    public void onStart() {
        super.onStart();
        Bundle result = new Bundle();
        try {
            requireOffline();
            onMain(() -> {
                for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
                    UserConfig.getInstance(account).loadConfig();
                }
                requireNoAccounts();
                return null;
            });

            Intent start = new Intent(Intent.ACTION_MAIN)
                    .setClassName(getTargetContext(), LAUNCH_ACTIVITY)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            progress("Launching the official activity");
            getTargetContext().startActivity(start);
            require(launcherResumed.await(18, TimeUnit.SECONDS), "Official launch activity did not resume");
            Activity activity = launcher;
            int account = onMain(() -> {
                requireNoAccounts();
                return UserConfig.selectedAccount;
            });
            INavigationLayout navigation = onMain(() -> navigationFor(activity));
            require(navigation != null, "Official navigation layout missing");

            ProfileActivity profile = openFixtureProfile(navigation, account);
            progress("Opening the actual profile menu with an empty gift cache");
            ConceptGiftFragment empty = openGiftFromProfile(navigation, profile);
            String emptyHint = onMain(() -> LocaleController.getString(R.string.ConceptGiftShowcaseEmpty));
            waitForView(empty, view -> view instanceof TextView && emptyHint.contentEquals(((TextView) view).getText()),
                    "The empty-cache message was not displayed");

            progress("Opening the actual profile menu with synthetic cache contents");
            onMain(() -> {
                navigation.onBackPressed();
                return null;
            });
            waitForView(profile, view -> navigation.getLastFragment() == profile, "Profile Back did not restore the profile");
            onMain(() -> {
                StarsController.GiftsList local = StarsController.getInstance(account)
                        .getProfileGiftsList(FIXTURE_DIALOG_ID, true);
                local.gifts.clear();
                local.gifts.add(savedGift(1L, FIRST_GIFT));
                local.gifts.add(savedGift(2L, SECOND_GIFT));
                TL_stars.SavedStarGift hidden = savedGift(3L, HIDDEN_GIFT);
                hidden.unsaved = true;
                local.gifts.add(hidden);
                return null;
            });
            ConceptGiftFragment populated = openGiftFromProfile(navigation, profile);
            waitForView(populated, view -> giftArtwork(view, FIRST_GIFT), "First fixture gift or its fallback icon missing");
            waitForView(populated, view -> giftArtwork(view, SECOND_GIFT), "Second fixture gift or its fallback icon missing");
            onMain(() -> {
                View root = populated.getFragmentView();
                require(navigation.getLastFragment() == populated, "Gift preview is no longer in official navigation");
                require(!contains(root, view -> visible(view) && descriptionStartsWith(view, HIDDEN_GIFT)),
                        "An unsaved gift was displayed");
                require(!contains(root, view -> visible(view) && view instanceof TextView
                                && emptyHint.contentEquals(((TextView) view).getText())),
                        "The populated view still shows the empty-cache message");
                requireNoAccounts();
                return null;
            });
            verifyPublicationPreview(navigation, populated, account);
            ChatMenuSmoke.verify(this, navigation, account, onMain(() -> localPublication(account, false)));
            onMain(() -> {
                requireNoAccounts();
                return null;
            });
            requireOffline();

            result.putString("status", "passed");
            result.putString("stream", "PASS: actual profile and chat menu entries in the official client, empty and synthetic gift cache, hidden-gift filtering, cached publication preview, exact source callback, official Back navigation, and no active accounts.\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable failure) {
            result.putString("status", "failed");
            result.putString("stream", Log.getStackTraceString(failure));
            finish(Activity.RESULT_CANCELED, result);
        }
    }

    private void verifyPublicationPreview(INavigationLayout navigation, ConceptGiftFragment origin, int account)
            throws Exception {
        progress("Showing a cached text message in the shared publication card");
        MessageObject message = onMain(() -> {
            MessageObject fixture = localPublication(account, false);
            require(ConceptPublicationFragment.canPreview(fixture), "The ordinary text fixture was rejected");
            require(!ConceptPublicationFragment.canPreview(localPublication(account, true)),
                    "A protected message was accepted");
            MessageObject spoiler = localPublication(account, false);
            spoiler.messageOwner.entities.add(new TLRPC.TL_messageEntitySpoiler());
            require(!ConceptPublicationFragment.canPreview(spoiler), "A spoiler was exposed in plain text");
            return fixture;
        });
        long[] openedSource = new long[3];
        ConceptPublicationFragment.SourceNavigation sourceNavigation = (dialogId, messageId) -> {
            require(navigation.getLastFragment() == origin, "Source callback ran before returning to the origin");
            openedSource[0] = dialogId;
            openedSource[1] = messageId;
            openedSource[2]++;
        };
        ConceptPublicationFragment preview = onMain(() -> showPublication(navigation, message, sourceNavigation));
        waitForView(preview, view -> view instanceof TextView && PUBLICATION_EXCERPT.contentEquals(((TextView) view).getText()),
                "The cached message was not rendered in the publication card");
        onMain(() -> {
            String label = LocaleController.getString(R.string.ConceptPublicationSource);
            View source = find(preview.getFragmentView(), view -> view instanceof Button
                    && label.contentEquals(((Button) view).getText()));
            require(source != null && source.performClick(), "The source action was missing or did not click");
            require(openedSource[0] == FIXTURE_DIALOG_ID && openedSource[1] == FIXTURE_PUBLICATION_ID
                    && openedSource[2] == 1, "Source callback did not preserve the exact dialog and message");
            return null;
        });
        waitForView(origin, view -> giftArtwork(view, FIRST_GIFT), "Source action did not restore official navigation");

        ConceptPublicationFragment secondPreview = onMain(() -> showPublication(navigation, message, sourceNavigation));
        waitForView(secondPreview, view -> view instanceof TextView && PUBLICATION_EXCERPT.contentEquals(((TextView) view).getText()),
                "The publication preview did not reopen");
        onMain(() -> {
            navigation.onBackPressed();
            return null;
        });
        waitForView(origin, view -> navigation.getLastFragment() == origin && giftArtwork(view, FIRST_GIFT),
                "Official Back did not restore the previous screen");
        onMain(() -> {
            require(navigation.getLastFragment() == origin && openedSource[2] == 1,
                    "Official Back did not preserve the origin without a second source callback");
            return null;
        });
    }

    private static MessageObject localPublication(int account, boolean protectedMessage) {
        TLRPC.TL_peerUser peer = new TLRPC.TL_peerUser();
        peer.user_id = FIXTURE_DIALOG_ID;
        TLRPC.TL_message message = new TLRPC.TL_message();
        message.id = FIXTURE_PUBLICATION_ID;
        message.peer_id = peer;
        message.from_id = peer;
        message.date = 1_700_000_000;
        message.message = PUBLICATION_EXCERPT;
        message.noforwards = protectedMessage;
        return new MessageObject(account, message, false, false);
    }

    private static ConceptPublicationFragment showPublication(INavigationLayout navigation, MessageObject message,
                                                              ConceptPublicationFragment.SourceNavigation sourceNavigation) {
        ConceptPublicationFragment fragment = new ConceptPublicationFragment(message, null, sourceNavigation);
        INavigationLayout.NavigationParams params = new INavigationLayout.NavigationParams(fragment)
                .setNoAnimation(true)
                .setCheckPresentFromDelegate(false);
        require(navigation.presentFragment(params), "Official navigation rejected the publication preview");
        require(navigation.getLastFragment() == fragment, "The publication preview did not enter the official stack");
        return fragment;
    }

    private static INavigationLayout navigationFor(Activity activity) throws ReflectiveOperationException {
        // Keep the test APK independent of the launcher's AndroidX compile classpath.
        Class<?> launcher = activity.getClass();
        INavigationLayout layer = (INavigationLayout) launcher.getMethod("getLayersActionBarLayout").invoke(activity);
        if (layer != null && layer.getView().isShown()) {
            return layer;
        }
        return (INavigationLayout) launcher.getMethod("getActionBarLayout").invoke(activity);
    }

    private ProfileActivity openFixtureProfile(INavigationLayout navigation, int account) throws Exception {
        ProfileActivity profile = onMain(() -> {
            TLRPC.TL_user peer = new TLRPC.TL_user();
            peer.id = FIXTURE_DIALOG_ID;
            peer.flags = (1 << 1) | (1 << 2);
            peer.first_name = "Offline";
            peer.last_name = "Fixture";
            MessagesController.getInstance(account).putUser(peer, true);

            Bundle args = new Bundle();
            args.putLong("user_id", FIXTURE_DIALOG_ID);
            ProfileActivity fragment = new ProfileActivity(args);
            fragment.setCurrentAccount(account);
            INavigationLayout.NavigationParams params = new INavigationLayout.NavigationParams(fragment)
                    .setNoAnimation(true)
                    .setCheckPresentFromDelegate(false);
            require(navigation.presentFragment(params), "The official profile refused the cached fixture peer");
            return fragment;
        });
        waitForView(profile, view -> navigation.getLastFragment() == profile, "The official profile was not displayed");
        return profile;
    }

    private ConceptGiftFragment openGiftFromProfile(INavigationLayout navigation, ProfileActivity profile)
            throws Exception {
        String overflowLabel = onMain(() -> LocaleController.getString(R.string.AccDescrMoreOptions));
        Predicate<View> isOverflow = view -> view instanceof ActionBarMenuItem
                && overflowLabel.equals(view.getContentDescription()) && visible(view);
        waitForView(profile, isOverflow, "The actual profile overflow is missing");
        return onMain(() -> {
            ActionBarMenuItem overflow = (ActionBarMenuItem) find(profile.getFragmentView(), isOverflow);
            require(overflow != null, "The actual profile overflow disappeared");
            require(overflow.performClick() && overflow.isSubMenuShowing(), "The actual profile overflow did not open");
            View option = overflow.getSubItem(CONCEPT_GIFT_SHOWCASE_ITEM);
            String label = LocaleController.getString(R.string.ConceptGiftShowcase);
            require(option != null && option.getVisibility() == View.VISIBLE && option.isEnabled()
                    && contains(option, view -> view instanceof TextView && label.contentEquals(((TextView) view).getText())),
                    "The debug gift option was not produced by the profile menu");
            require(option.performClick(), "The actual profile gift option did not click");
            BaseFragment opened = navigation.getLastFragment();
            require(opened instanceof ConceptGiftFragment, "The profile menu did not open a shared gift fragment");
            return (ConceptGiftFragment) opened;
        });
    }

    private static TL_stars.SavedStarGift savedGift(long id, String title) {
        TL_stars.TL_starGift model = new TL_stars.TL_starGift();
        model.id = id;
        model.title = title;
        TL_stars.SavedStarGift saved = new TL_stars.SavedStarGift();
        saved.saved_id = id;
        saved.gift = model;
        return saved;
    }

    private void requireOffline() {
        Context target = getTargetContext();
        ConnectivityManager connectivity = target.getSystemService(ConnectivityManager.class);
        require(Settings.Global.getInt(target.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0) == 1,
                "Enable airplane mode on the isolated emulator before running this test");
        require(connectivity != null && connectivity.getActiveNetwork() == null,
                "An active Android network is available");
    }

    private static void requireNoAccounts() {
        for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
            require(!UserConfig.getInstance(account).isClientActivated(), "An account is active in slot " + account);
        }
    }

    void waitForView(BaseFragment fragment, Predicate<View> predicate, String failure) throws Exception {
        long deadline = SystemClock.uptimeMillis() + 10_000;
        do {
            if (onMain(() -> {
                View root = fragment.getFragmentView();
                INavigationLayout navigation = fragment.getParentLayout();
                return root != null && root.hasWindowFocus() && navigation != null
                        && !navigation.checkTransitionAnimation()
                        && contains(root, view -> visible(view) && predicate.test(view));
            })) {
                return;
            }
            SystemClock.sleep(100);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new AssertionError(failure);
    }

    <T> T onMain(Callable<T> work) throws Exception {
        FutureTask<T> task = new FutureTask<>(work);
        require(main.post(task), "The official main thread rejected the test action");
        try {
            return task.get(12, TimeUnit.SECONDS);
        } finally {
            task.cancel(false);
        }
    }

    void progress(String message) {
        Bundle data = new Bundle();
        data.putString("stream", message + "\n");
        sendStatus(1, data);
    }

    private static boolean giftArtwork(View view, String title) {
        return view instanceof ImageView && descriptionStartsWith(view, title) && ((ImageView) view).getDrawable() != null;
    }

    private static boolean descriptionStartsWith(View view, String title) {
        CharSequence description = view.getContentDescription();
        return description != null && description.toString().startsWith(title);
    }

    static boolean visible(View view) {
        return view.isShown() && view.getGlobalVisibleRect(new Rect());
    }

    private static boolean contains(View view, Predicate<View> predicate) {
        return find(view, predicate) != null;
    }

    static View find(View view, Predicate<View> predicate) {
        if (view == null || predicate.test(view)) {
            return view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                View child = find(group.getChildAt(index), predicate);
                if (child != null) {
                    return child;
                }
            }
        }
        return null;
    }

    static void require(boolean condition, String failure) {
        if (!condition) {
            throw new AssertionError(failure);
        }
    }
}

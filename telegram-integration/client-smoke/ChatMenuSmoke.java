package org.telegram.ui.concept.test;

import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.concept.ConceptPublicationFragment;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Exercises the pinned client's actual chat, context menu and return-to-source action offline. */
final class ChatMenuSmoke {
    private ChatMenuSmoke() {}

    static void verify(GiftClientSmoke smoke, INavigationLayout navigation, int account, MessageObject fixture)
            throws Exception {
        final long dialogId = fixture.getDialogId();
        final int messageId = fixture.getId();
        final String excerpt = fixture.messageText.toString();
        smoke.progress("Opening the official chat with a locally cached fixture");

        CountDownLatch cacheWritten = new CountDownLatch(1);
        smoke.onMain(() -> {
            TLRPC.User peer = MessagesController.getInstance(account).getUser(dialogId);
            GiftClientSmoke.require(peer != null, "The synthetic peer must already be in the client cache");
            // from_id is serialized only when its flag is present on the ordinary TL message.
            fixture.messageOwner.from_id = fixture.messageOwner.peer_id;
            fixture.messageOwner.flags |= 256;
            fixture.messageOwner.unread = false;
            MessagesStorage storage = MessagesStorage.getInstance(account);
            storage.putUsersAndChats(Collections.singletonList(peer), null, true, true);
            storage.putMessages(new ArrayList<>(Collections.singletonList(fixture.messageOwner)),
                    true, true, false, 0, ChatActivity.MODE_DEFAULT, 0L);
            storage.getStorageQueue().postRunnable(cacheWritten::countDown);
            return null;
        });
        GiftClientSmoke.require(cacheWritten.await(12, TimeUnit.SECONDS), "The local fixture cache did not settle");
        ChatActivity chat = smoke.onMain(() -> {
            Bundle args = new Bundle();
            args.putLong("user_id", dialogId);
            ChatActivity result = new ChatActivity(args);
            result.setCurrentAccount(account);
            GiftClientSmoke.require(navigation.presentFragment(new INavigationLayout.NavigationParams(result)
                            .setNoAnimation(true).setCheckPresentFromDelegate(false)),
                    "The official navigation rejected the synthetic chat");
            GiftClientSmoke.require(result.getDialogId() == dialogId, "Unexpected synthetic chat dialog");
            return result;
        });

        try {
            smoke.waitForView(chat, view -> isFixtureCell(view, dialogId, messageId),
                    "The cached fixture did not bind to a chat row");
        } catch (AssertionError missingRow) {
            smoke.progress("Delivering the same fixture through the official cached history event");
            smoke.onMain(() -> {
                emitCachedHistory(navigation, chat, account, fixture);
                return null;
            });
            smoke.waitForView(chat, view -> isFixtureCell(view, dialogId, messageId), missingRow.getMessage());
        }

        ChatMessageCell cell = smoke.onMain(() -> {
            View hit = GiftClientSmoke.find(chat.getFragmentView(), view -> GiftClientSmoke.visible(view)
                    && isFixtureCell(view, dialogId, messageId));
            GiftClientSmoke.require(hit instanceof ChatMessageCell, "The visible cached chat row disappeared");
            return (ChatMessageCell) hit;
        });
        int[] center = smoke.onMain(() -> {
            Method eligible = ChatActivity.class.getDeclaredMethod("canPreviewConceptPublication", MessageObject.class);
            eligible.setAccessible(true);
            GiftClientSmoke.require((Boolean) eligible.invoke(chat, cell.getMessageObject()),
                    "The bound cached fixture was rejected by the publication menu");
            Rect shown = new Rect();
            GiftClientSmoke.require(cell.getLocalVisibleRect(shown), "The fixture cell is clipped");
            int[] location = new int[2];
            cell.getLocationOnScreen(location);
            Rect bubble = new Rect(cell.getBackgroundDrawableLeft(), cell.getBackgroundDrawableTop(),
                    cell.getBackgroundDrawableRight(), cell.getBackgroundDrawableBottom());
            GiftClientSmoke.require(bubble.intersect(shown), "The message bubble has no visible touch target");
            return new int[]{location[0] + bubble.centerX(), location[1] + bubble.centerY(),
                    bubble.centerX(), bubble.centerY()};
        });
        smoke.progress("Tapping the real chat bubble and selecting its publication menu row");
        tapBubble(smoke, center[0], center[1]);
        String menuLabel = smoke.onMain(() -> LocaleController.getString(R.string.ConceptPublicationPreview));
        ConceptPublicationFragment fromTouch = openFromMenu(smoke, navigation, chat, menuLabel, 3_000);
        if (fromTouch == null) {
            smoke.progress("Opening the official context menu on the same bound chat bubble");
            smoke.onMain(() -> {
                Method show = ChatActivity.class.getDeclaredMethod("createMenu", View.class, boolean.class,
                        boolean.class, float.class, float.class, boolean.class);
                show.setAccessible(true);
                GiftClientSmoke.require((Boolean) show.invoke(chat, cell, true, false,
                                (float) center[2], (float) center[3], false),
                        "The official context menu refused the bound chat bubble");
                return null;
            });
            fromTouch = openFromMenu(smoke, navigation, chat, menuLabel, 7_000);
        }
        GiftClientSmoke.require(fromTouch != null, "The real message menu did not display the publication preview row");
        ConceptPublicationFragment preview = fromTouch;
        smoke.waitForView(preview, view -> view instanceof TextView
                        && excerpt.contentEquals(((TextView) view).getText()),
                "The menu preview did not display the cached message");

        smoke.onMain(() -> {
            String label = LocaleController.getString(R.string.ConceptPublicationSource);
            View source = GiftClientSmoke.find(preview.getFragmentView(), view -> view instanceof Button
                    && label.contentEquals(((Button) view).getText()));
            chat.highlightMessageId = Integer.MAX_VALUE;
            GiftClientSmoke.require(source != null && source.performClick(), "The source button was missing");
            return null;
        });
        smoke.waitForView(chat, view -> navigation.getLastFragment() == chat
                        && chat.getDialogId() == dialogId && chat.highlightMessageId == messageId
                        && isFixtureCell(view, dialogId, messageId),
                "The source action did not highlight the exact message in the official chat");
    }

    @SuppressWarnings("unchecked")
    private static void emitCachedHistory(INavigationLayout navigation, ChatActivity chat, int account,
                                          MessageObject fixture) throws ReflectiveOperationException {
        GiftClientSmoke.require(navigation.getLastFragment() == chat, "The official chat is not the active fragment");
        Field queueField = ChatActivity.class.getDeclaredField("waitingForLoad");
        queueField.setAccessible(true);
        List<Integer> pending = (List<Integer>) queueField.get(chat);
        int loadIndex;
        if (pending.isEmpty()) {
            loadIndex = 10_001;
            pending.add(loadIndex);
        } else {
            loadIndex = pending.get(0);
        }
        chat.didReceivedNotification(NotificationCenter.messagesDidLoad, account, fixture.getDialogId(), 1,
                new ArrayList<>(Collections.singletonList(fixture)), true, 0, fixture.getId(), 0,
                fixture.messageOwner.date, 0, true, chat.getClassGuid(), loadIndex, fixture.getId(), 0,
                ChatActivity.MODE_DEFAULT);
    }

    private static boolean isFixtureCell(View view, long dialogId, int messageId) {
        if (!(view instanceof ChatMessageCell)) {
            return false;
        }
        MessageObject message = ((ChatMessageCell) view).getMessageObject();
        return message != null && message.getDialogId() == dialogId && message.getId() == messageId;
    }

    private static void tapBubble(GiftClientSmoke smoke, int x, int y) {
        long downTime = SystemClock.uptimeMillis();
        sendPointer(smoke, downTime, MotionEvent.ACTION_DOWN, x, y);
        SystemClock.sleep(70);
        sendPointer(smoke, downTime, MotionEvent.ACTION_UP, x, y);
    }

    private static void sendPointer(GiftClientSmoke smoke, long downTime, int action, int x, int y) {
        MotionEvent event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0);
        try {
            event.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            smoke.sendPointerSync(event);
        } finally {
            event.recycle();
        }
    }

    private static ConceptPublicationFragment openFromMenu(GiftClientSmoke smoke, INavigationLayout navigation,
                                                          ChatActivity chat, String label, int timeout) throws Exception {
        Field itemsField = ChatActivity.class.getDeclaredField("scrimPopupWindowItems");
        itemsField.setAccessible(true);
        long deadline = SystemClock.uptimeMillis() + timeout;
        do {
            boolean clicked = smoke.onMain(() -> {
                View[] items = (View[]) itemsField.get(chat);
                if (items == null) {
                    return false;
                }
                for (View item : items) {
                    if (item != null && GiftClientSmoke.visible(item)
                            && GiftClientSmoke.find(item, view -> view instanceof TextView
                                    && label.contentEquals(((TextView) view).getText())) != null) {
                        return item.performClick();
                    }
                }
                return false;
            });
            if (clicked) {
                return smoke.onMain(() -> {
                    GiftClientSmoke.require(navigation.getLastFragment() instanceof ConceptPublicationFragment,
                            "The real publication menu row did not enter the shared preview");
                    return (ConceptPublicationFragment) navigation.getLastFragment();
                });
            }
            SystemClock.sleep(100);
        } while (SystemClock.uptimeMillis() < deadline);
        return null;
    }
}

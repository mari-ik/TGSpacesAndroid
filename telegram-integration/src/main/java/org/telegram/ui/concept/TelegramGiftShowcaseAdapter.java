package org.telegram.ui.concept;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;

import dev.enodia.spaces.ui.gifts.ArtworkProvider;
import dev.enodia.spaces.ui.gifts.GiftItem;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.ActionBar.Theme;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

public final class TelegramGiftShowcaseAdapter implements ArtworkProvider {
    private static final int PREVIEW_LIMIT = 12;

    private final int account;
    private final Theme.ResourcesProvider resourcesProvider;
    private final LinkedHashMap<String, TL_stars.SavedStarGift> gifts = new LinkedHashMap<>();
    private final ArrayList<LocalArtwork> artwork = new ArrayList<>();

    public TelegramGiftShowcaseAdapter(int account, Theme.ResourcesProvider resourcesProvider) {
        this.account = account;
        this.resourcesProvider = resourcesProvider;
    }

    public List<GiftItem> snapshot(List<TL_stars.SavedStarGift> loadedGifts) {
        releaseArtwork();
        gifts.clear();
        ArrayList<GiftItem> result = new ArrayList<>();
        if (loadedGifts == null) {
            return result;
        }
        for (TL_stars.SavedStarGift saved : loadedGifts) {
            if (saved == null || saved.gift == null || saved.unsaved || saved.refunded) {
                continue;
            }
            String id = saved.saved_id != 0 ? "saved:" + saved.saved_id
                    : "message:" + saved.msg_id + ":" + saved.gift.id + ":" + saved.gift.num + ":" + saved.date;
            if (gifts.containsKey(id)) {
                continue;
            }
            String title = !TextUtils.isEmpty(saved.gift.title) ? saved.gift.title
                    : LocaleController.getString(R.string.Gift2TitleProfile);
            gifts.put(id, saved);
            result.add(new GiftItem(id, title, author(saved.gift.released_by)));
            if (result.size() == PREVIEW_LIMIT) {
                break;
            }
        }
        return result;
    }

    public TL_stars.SavedStarGift findGift(String id) {
        return gifts.get(id);
    }

    private String author(TLRPC.Peer peer) {
        if (peer == null) {
            return "Telegram";
        }
        long id = DialogObject.getPeerDialogId(peer);
        MessagesController controller = MessagesController.getInstance(account);
        if (id > 0) {
            TLRPC.User user = controller.getUser(id);
            if (user != null) {
                return UserObject.getUserName(user);
            }
        } else if (id < 0) {
            TLRPC.Chat chat = controller.getChat(-id);
            if (chat != null && !TextUtils.isEmpty(chat.title)) {
                return chat.title;
            }
        }
        return LocaleController.getString(R.string.ConceptGiftAuthorUnknown);
    }

    @Override
    public void bind(ImageView imageView, GiftItem item) {
        Drawable fallback = imageView.getContext().getDrawable(R.drawable.msg_gift_premium).mutate();
        fallback.setColorFilter(new PorterDuffColorFilter(
                Theme.getColor(Theme.key_windowBackgroundWhiteBlueIcon, resourcesProvider), PorterDuff.Mode.SRC_IN));
        TL_stars.SavedStarGift saved = gifts.get(item.getId());
        TLRPC.Document document = saved == null ? null : saved.gift.getDocument();
        File cached = cachedArtwork(document);
        if (cached == null) {
            imageView.setImageDrawable(fallback);
            return;
        }
        LocalArtwork drawable = new LocalArtwork(imageView, account, cached, fallback);
        artwork.add(drawable);
        imageView.setImageDrawable(drawable);
        drawable.attachIfNeeded();
    }

    private File cachedArtwork(TLRPC.Document document) {
        if (document == null) {
            return null;
        }
        FileLoader loader = FileLoader.getInstance(account);
        if (document.mime_type != null && document.mime_type.startsWith("image/")) {
            File original = loader.getPathToAttach(document, true);
            if (original.isFile()) {
                return original;
            }
        }
        TLRPC.PhotoSize thumbnail = FileLoader.getClosestPhotoSizeWithSize(document.thumbs, 192);
        if (thumbnail == null || thumbnail.location == null) {
            return null;
        }
        File file = loader.getPathToAttach(thumbnail, true);
        return file.isFile() ? file : null;
    }

    public void releaseArtwork() {
        for (LocalArtwork drawable : artwork) {
            drawable.release();
        }
        artwork.clear();
    }

    private static final class LocalArtwork extends Drawable implements View.OnAttachStateChangeListener {
        private final ImageView host;
        private final ImageReceiver receiver;
        private boolean attached;

        LocalArtwork(ImageView host, int account, File file, Drawable fallback) {
            this.host = host;
            receiver = new ImageReceiver(host);
            receiver.setCurrentAccount(account);
            receiver.setAspectFit(true);
            receiver.setAllowLoadingOnAttachedOnly(true);
            receiver.setImage(file.getAbsolutePath(), "192_192", fallback, "webp", file.length());
            host.addOnAttachStateChangeListener(this);
        }

        void attachIfNeeded() {
            if (host.isAttachedToWindow() && !attached) {
                attached = true;
                receiver.onAttachedToWindow();
            }
        }

        void release() {
            host.removeOnAttachStateChangeListener(this);
            if (attached) {
                receiver.onDetachedFromWindow();
                attached = false;
            }
            receiver.clearImage();
        }

        @Override
        public void onViewAttachedToWindow(View view) {
            attachIfNeeded();
        }

        @Override
        public void onViewDetachedFromWindow(View view) {
            if (attached) {
                receiver.onDetachedFromWindow();
                attached = false;
            }
        }

        @Override
        public void draw(Canvas canvas) {
            receiver.setImageCoords(getBounds());
            receiver.draw(canvas);
        }

        @Override
        public void setAlpha(int alpha) {
            receiver.setAlpha(alpha / 255f);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(ColorFilter filter) {
            receiver.setColorFilter(filter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }

        @Override
        public int getIntrinsicWidth() {
            return AndroidUtilities.dp(96);
        }

        @Override
        public int getIntrinsicHeight() {
            return AndroidUtilities.dp(96);
        }
    }
}

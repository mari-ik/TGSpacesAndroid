package org.telegram.ui.concept;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import dev.enodia.spaces.ui.gifts.GiftItem;
import dev.enodia.spaces.ui.gifts.GiftShowcaseView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.Stars.StarGiftSheet;
import org.telegram.ui.Stars.StarsController;

import java.util.List;

public final class ConceptGiftFragment extends BaseFragment {
    private final long dialogId;
    private final StarsController.GiftsList cachedGifts;
    private TelegramGiftShowcaseAdapter adapter;
    private GiftShowcaseView showcase;
    private TextView emptyView;
    private ContentLayout content;

    public ConceptGiftFragment(int account, long dialogId, StarsController.GiftsList cachedGifts,
                               Theme.ResourcesProvider resourcesProvider) {
        setCurrentAccount(account);
        this.dialogId = dialogId;
        this.cachedGifts = cachedGifts;
        this.resourceProvider = resourcesProvider;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle(LocaleController.getString(R.string.ConceptGiftShowcase));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        if (adapter != null) {
            adapter.releaseArtwork();
        }
        adapter = new TelegramGiftShowcaseAdapter(currentAccount, getResourceProvider());
        content = new ContentLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = AndroidUtilities.dp(16);
        content.setPadding(padding, padding, padding, padding);

        showcase = new GiftShowcaseView(context);
        showcase.setLabels(
                LocaleController.getString(R.string.ConceptGiftShowcaseViewAll),
                LocaleController.getString(R.string.ConceptGiftShowcaseAuthor),
                LocaleController.getString(R.string.ConceptGiftShowcaseEmptyState));
        showcase.setHeading(LocaleController.getString(R.string.ProfileGifts));
        showcase.setArtworkProvider(adapter);
        showcase.setListener(new GiftShowcaseView.Listener() {
            @Override
            public void onGiftClick(String giftId) {
                TL_stars.SavedStarGift gift = adapter.findGift(giftId);
                if (gift != null && getParentActivity() != null) {
                    new StarGiftSheet(getContext(), currentAccount, dialogId, getResourceProvider())
                            .set(gift, cachedGifts).show();
                }
            }

            @Override
            public void onViewAll() {
                Bundle args = new Bundle();
                args.putLong(dialogId > 0 ? "user_id" : "chat_id", Math.abs(dialogId));
                args.putBoolean("open_gifts", true);
                ProfileActivity profile = new ProfileActivity(args);
                profile.setCurrentAccount(currentAccount);
                presentFragment(profile);
            }
        });
        content.addView(showcase, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        emptyView = new TextView(context);
        emptyView.setText(LocaleController.getString(R.string.ConceptGiftShowcaseEmpty));
        emptyView.setTextSize(14);
        emptyView.setPadding(padding, padding, padding, padding);
        content.addView(emptyView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        ScrollView scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);
        scrollView.addView(content);
        fragmentView = scrollView;
        refreshSnapshot();
        content.updateColors();
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (showcase != null) {
            refreshSnapshot();
            content.updateColors();
        }
    }

    private void refreshSnapshot() {
        List<GiftItem> items = adapter.snapshot(cachedGifts == null ? null : cachedGifts.gifts);
        showcase.setGifts(items);
        emptyView.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onFragmentDestroy() {
        if (adapter != null) {
            adapter.releaseArtwork();
        }
        super.onFragmentDestroy();
    }

    private final class ContentLayout extends LinearLayout implements Theme.Colorable {
        ContentLayout(Context context) {
            super(context);
        }

        @Override
        public void updateColors() {
            if (showcase == null || emptyView == null) {
                return;
            }
            adapter.releaseArtwork();
            showcase.setTheme(TelegramGiftTheme.from(getResourceProvider()));
            emptyView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, getResourceProvider()));
            if (fragmentView != null) {
                fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray, getResourceProvider()));
            }
        }
    }
}

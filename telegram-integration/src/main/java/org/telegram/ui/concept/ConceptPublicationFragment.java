package org.telegram.ui.concept;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import dev.enodia.spaces.ui.feed.PublicationCard;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.util.Collections;
import java.util.Objects;

public final class ConceptPublicationFragment extends BaseFragment {
    public interface SourceNavigation {
        void showMessage(long dialogId, int messageId);
    }

    private final long dialogId;
    private final int messageId;
    private final String excerpt;
    private final SourceNavigation sourceNavigation;

    public ConceptPublicationFragment(MessageObject message, Theme.ResourcesProvider resourcesProvider,
                                      SourceNavigation sourceNavigation) {
        if (!canPreview(message)) {
            throw new IllegalArgumentException("The publication preview needs an ordinary cached text message");
        }
        setCurrentAccount(message.currentAccount);
        this.resourceProvider = resourcesProvider;
        this.dialogId = message.getDialogId();
        this.messageId = message.getId();
        this.excerpt = message.messageText.toString();
        this.sourceNavigation = Objects.requireNonNull(sourceNavigation);
    }

    public static boolean canPreview(MessageObject message) {
        if (message == null || message.messageOwner == null || message.type != MessageObject.TYPE_TEXT
                || message.getId() <= 0 || message.getDialogId() == 0 || message.deleted
                || message.isSponsored() || message.isEphemeral() || message.scheduled || message.getGroupId() != 0
                || message.messageOwner.ttl_period != 0 || message.messageOwner.noforwards || !message.isMediaEmpty(false)
                || message.messageOwner.action != null && !(message.messageOwner.action instanceof TLRPC.TL_messageActionEmpty)
                || TextUtils.isEmpty(message.messageText)) {
            return false;
        }
        for (TLRPC.MessageEntity entity : message.messageOwner.entities) {
            if (entity instanceof TLRPC.TL_messageEntitySpoiler) {
                return false;
            }
        }
        return true;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle(LocaleController.getString(R.string.ConceptPublicationPreview));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        int padding = AndroidUtilities.dp(16);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(padding, padding, padding, padding);
        content.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundGray));
        View card = PublicationCard.create(context, null, LocaleController.getString(R.string.ConceptPublicationMessage),
                "", excerpt, null, Collections.emptyList(), getThemedColor(Theme.key_windowBackgroundWhite),
                getThemedColor(Theme.key_windowBackgroundWhiteBlackText), getThemedColor(Theme.key_windowBackgroundWhiteGrayText),
                this::returnToSource, null);
        content.addView(card, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        Button source = new Button(context);
        source.setAllCaps(false);
        source.setText(LocaleController.getString(R.string.ConceptPublicationSource));
        source.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlueText));
        source.setBackground(Theme.createSelectorDrawable(getThemedColor(Theme.key_listSelector), 2));
        source.setOnClickListener(view -> returnToSource());
        LinearLayout.LayoutParams sourceLayout = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        sourceLayout.topMargin = AndroidUtilities.dp(8);
        content.addView(source, sourceLayout);

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.addView(content);
        fragmentView = scroll;
        return fragmentView;
    }

    private void returnToSource() {
        if (finishFragment(false)) {
            sourceNavigation.showMessage(dialogId, messageId);
        }
    }
}

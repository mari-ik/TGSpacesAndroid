package dev.enodia.spaces.demo;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

import dev.enodia.spaces.ui.identity.IdentityPresentation;

final class PublicationController {
    private final DemoState state;
    private final FeedData feedData;
    private final IdentityData identities;
    private final SpaceData spaces;

    PublicationController(DemoState state, FeedData feedData, IdentityData identities, SpaceData spaces) {
        this.state = state;
        this.feedData = feedData;
        this.identities = identities;
        this.spaces = spaces;
    }

    boolean isOwnPublication(FeedData.Post post) {
        if (!"profile".equals(post.sourceKind)) {
            return false;
        }
        try {
            return identities.profile(post.sourceId).owned;
        } catch (IllegalArgumentException unknownDemoProfile) {
            return false;
        }
    }

    boolean canParticipate(FeedData.Post post) {
        if (!canOpenPublication(post)) {
            return false;
        }
        if (!"space".equals(post.sourceKind)) {
            return true;
        }
        SpaceData.Space space = spaces.findSpace(post.sourceId);
        return space != null && state.spaces.isMember(space);
    }

    List<String> authoredPosts(String kind, String sourceId, boolean includePrivate) {
        List<String> ids = new ArrayList<>();
        for (FeedData.Post post : feedData.localPosts()) {
            if (kind.equals(post.sourceKind) && sourceId.equals(post.sourceId) && canOpenPublication(post)
                    && (includePrivate || "public".equals(post.audience))) {
                ids.add(post.id);
            }
        }
        return ids;
    }

    PublicationDraft.Source publicationSource(SpaceData.Space space) {
        return new PublicationDraft.Source(space.id, space.name, space.roleId, space.logo, true, space.isPublic);
    }

    PublicationDraft.Source personalPublicationSource() {
        IdentityData.Profile profile = identities.profile("personal");
        IdentityPresentation presentation = state.profiles.presentation(profile);
        IdentityData.Privacy privacy = state.profiles.privacy(profile);
        return new PublicationDraft.Source(profile.id, presentation.name, profile.id, presentation.photo, false,
                privacy.wall && privacy.audience == IdentityData.Audience.EVERYONE);
    }

    List<PublicationDraft.Source> publicationSources() {
        List<PublicationDraft.Source> sources = new ArrayList<>();
        sources.add(personalPublicationSource());
        for (SpaceData.Space space : spaces.all()) {
            if (state.spaces.canManage(space)) {
                sources.add(publicationSource(space));
            }
        }
        return sources;
    }

    void registerPublication(Context context, PublicationDraft draft, int index) {
        PublicationDraft.Source source = draft.sourceSpace ? publicationSource(spaces.space(draft.sourceId))
                : personalPublicationSource();
        FeedData.Post post = draft.toPost(context, "demo-publication-" + index, source);
        feedData.addPublished(post, draft.recommended);
    }

    boolean canOpenPublication(FeedData.Post post) {
        if (post == null) {
            return false;
        }
        if (!"space".equals(post.sourceKind)) {
            String previewId = state.profiles.previewId;
            if ("profile".equals(post.sourceKind) && post.sourceId.equals(previewId)) {
                IdentityData.Profile author = state.profiles.profile(identities, previewId);
                IdentityData.Privacy privacy = state.profiles.privacy(author);
                return privacy.permits(null) && privacy.wall && !"private".equals(post.audience);
            }
            return !"private".equals(post.audience) || !feedData.localPosts().contains(post) || previewId == null;
        }
        SpaceData.Space space = spaces.findSpace(post.sourceId);
        return space != null && (state.spaces.isMember(space)
                || space.isPublic && "public".equals(post.audience));
    }

    boolean beginPublication(String id) {
        HomeSession.Destination origin = state.home.current();
        PublicationDraft.Source source;
        if (id.isEmpty() && origin.page == HomeSession.Page.LIVE) {
            source = personalPublicationSource();
        } else {
            if (id.isEmpty() || origin.page != HomeSession.Page.SPACES || !origin.id.equals(id)) {
                return false;
            }
            SpaceData.Space space = spaces.findSpace(id);
            if (space == null || !state.spaces.canManage(space)) {
                return false;
            }
            source = publicationSource(space);
        }
        state.publicationDraft = new PublicationDraft(source);
        return true;
    }

    boolean publish(Context context, PublicationDraft.Source source) {
        PublicationDraft draft = state.publicationDraft;
        if (draft == null || draft.error(source) != 0) {
            return false;
        }
        registerPublication(context, draft, state.publishedPosts.size());
        state.publishedPosts.add(draft);
        state.publicationDraft = null;
        if (source.space) {
            SpaceSession.Detail detail = state.spaces.detail(spaces.space(source.id));
            detail.tab = SpaceSession.Tab.FEED;
            detail.scroll.put(SpaceSession.Tab.FEED, 0);
            state.home.replace(HomeSession.Page.SPACES, source.id);
        } else {
            state.profiles.closePreview();
            state.profiles.select(source.id);
            state.profiles.scroll.remove(source.id + ":" + ProfileSession.Section.WALL + ":false");
            state.home.replace(HomeSession.Page.PROFILE, "self");
        }
        return true;
    }
}

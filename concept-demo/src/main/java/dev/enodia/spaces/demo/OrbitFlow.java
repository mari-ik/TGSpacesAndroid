package dev.enodia.spaces.demo;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.format.DateFormat;
import android.view.View;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import dev.enodia.spaces.ui.home.HomeViews;

final class OrbitFlow {
    interface Host {
        void back();
        void render();
        void openConversations(String spaceId);
        void openMembers(String spaceId);
        void openMaterial(String spaceId, String materialId);
    }

    private static final String ARTWORK = "orbit_compass";
    private static final String MATERIAL_LINK = "material:";

    private enum Question {
        ORIENTATION, MATERIALS, MEMBERS;

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Question from(String id) {
            for (Question question : values()) {
                if (question.id().equals(id)) {
                    return question;
                }
            }
            return null;
        }
    }

    private final Context context;
    private final SpaceData spaces;
    private final SpaceSession memberships;
    private final OrbitSession session;
    private final Host host;
    private final Locale locale;

    OrbitFlow(Context context, SpaceData spaces, SpaceSession memberships, OrbitSession session, Host host) {
        this.context = context;
        this.spaces = spaces;
        this.memberships = memberships;
        this.session = session;
        this.host = host;
        locale = context.getResources().getConfiguration().getLocales().get(0);
    }

    boolean available(String spaceId) {
        if (!OrbitFixture.SCOPES.containsKey(spaceId)) {
            return false;
        }
        SpaceData.Space space = spaces.space(spaceId);
        return space.hasAssistant && memberships.isMember(space);
    }

    View view(String spaceId) {
        boolean available = available(spaceId);
        HomeViews views = new HomeViews(context, HomeViews.Theme.dark(), this::label, this::art,
                new HomeViews.Actions() {
                    @Override public void perform(String action, String id) {
                        if (HomeViews.BACK.equals(action)) {
                            host.back();
                        } else if (OrbitFlow.this.available(spaceId)) {
                            if (HomeViews.PROMPT.equals(action) && Question.from(id) != null) {
                                session.ask(spaceId, id, DateFormat.getTimeFormat(context).format(new Date()));
                                host.render();
                            } else if (HomeViews.CONVERSATION_LINK.equals(action)) {
                                openReference(spaces.space(spaceId), id);
                            }
                        }
                    }

                    @Override public void search(String query) {}
                });
        HomeViews.Entry assistant = new HomeViews.Entry("orbit", "assistants", OrbitFixture.NAME,
                string(available ? "intro" : "unavailable"), "", ARTWORK, "", false,
                Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), true);
        if (!available) {
            return views.conversation(assistant, string("subtitle"), string("members_only"),
                    Collections.emptyList(), Collections.emptyList(), false, false, "");
        }
        SpaceData.Space space = spaces.space(spaceId);
        List<HomeViews.Tile> prompts = new ArrayList<>();
        for (Question question : Question.values()) {
            prompts.add(new HomeViews.Tile(question.id(), questionText(question), "", "chat"));
        }
        List<HomeViews.Message> messages = new ArrayList<>();
        for (OrbitSession.Exchange exchange : session.history(spaceId)) {
            Question question = Question.from(exchange.questionId);
            if (question != null) {
                messages.add(new HomeViews.Message(questionText(question), exchange.time, true));
                messages.add(answer(space, question, exchange.time));
            }
        }
        return views.conversation(assistant, string("subtitle"), format("notice", space.name), prompts, messages,
                false, false, string("sources_note"),
                dev.enodia.spaces.ui.messaging.ChatAppearance.Palette.fromKey(space.chatPalette));
    }

    private HomeViews.Message answer(SpaceData.Space space, Question question, String time) {
        List<HomeViews.Tile> links = new ArrayList<>();
        String text;
        switch (question) {
            case ORIENTATION:
                text = space.about.isEmpty() ? space.description : space.about;
                links.add(new HomeViews.Tile("conversations", string("conversations"), "", ""));
                break;
            case MATERIALS:
                for (SpaceData.Material material : allowedMaterials(space)) {
                    links.add(new HomeViews.Tile(MATERIAL_LINK + material.id, material.title, "", ""));
                }
                text = string(links.isEmpty() ? "no_materials" : "materials_answer");
                break;
            case MEMBERS:
                text = string("members_answer");
                links.add(new HomeViews.Tile("members", string("members"), "", ""));
                break;
            default:
                throw new IllegalArgumentException("Unsupported Orbit example");
        }
        return new HomeViews.Message(text, time, false, links);
    }

    private List<SpaceData.Material> allowedMaterials(SpaceData.Space space) {
        List<SpaceData.Material> result = new ArrayList<>();
        List<String> granted = OrbitFixture.SCOPES.get(space.id);
        for (SpaceData.Material material : space.materials) {
            if (granted.contains(material.id)) {
                result.add(material);
            }
        }
        return result;
    }

    private void openReference(SpaceData.Space space, String id) {
        if (id.startsWith(MATERIAL_LINK)) {
            String materialId = id.substring(MATERIAL_LINK.length());
            for (SpaceData.Material material : allowedMaterials(space)) {
                if (material.id.equals(materialId)) {
                    host.openMaterial(space.id, materialId);
                    return;
                }
            }
        } else if ("conversations".equals(id)) {
            host.openConversations(space.id);
        } else if ("members".equals(id)) {
            host.openMembers(space.id);
        }
    }

    private String questionText(Question question) {
        return string("question_" + question.id());
    }

    private String label(String key) {
        switch (key) {
            case "back":
                return string("back");
            case "assistant_welcome":
                return string("welcome");
            case "assistant_message":
                return string("composer");
            default:
                throw new IllegalArgumentException("Unexpected Orbit label " + key);
        }
    }

    private String string(String key) {
        return format(key);
    }

    private String format(String key, Object... values) {
        int id = DemoResources.string("orbit_" + key);
        if (id == 0) {
            throw new IllegalArgumentException("Missing Orbit label " + key);
        }
        return values.length == 0 ? context.getString(id) : String.format(locale, context.getString(id), values);
    }

    private Drawable art(String key) {
        if (!ARTWORK.equals(key)) {
            return null;
        }
        int id = DemoResources.drawable(ARTWORK);
        return id == 0 ? null : context.getDrawable(id);
    }
}

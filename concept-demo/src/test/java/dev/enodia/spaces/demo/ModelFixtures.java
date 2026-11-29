package dev.enodia.spaces.demo;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class ModelFixtures {
    private ModelFixtures() { }

    static IdentityData.Profile profile(String id, boolean owned, boolean subprofile,
                                        boolean savedContact, String... contexts) throws JSONException {
        return new IdentityData.Profile(profileJson(id, owned, subprofile, savedContact, contexts));
    }

    static JSONObject profileJson(String id, boolean owned, boolean subprofile,
                                  boolean savedContact, String... contexts) throws JSONException {
        JSONObject profile = new JSONObject();
        for (String field : new String[] {"photo", "nameGiftId", "avatarGiftId", "identityLabel", "occupation",
                "bio", "about", "city", "status", "websiteLabel"}) {
            profile.put(field, "");
        }
        for (String field : new String[] {"interests", "skills", "experience", "spaceIds"}) {
            profile.put(field, new JSONArray());
        }
        profile.put("id", id).put("name", "Demo " + id).put("username", "demo_" + id)
                .put("tint", "blue").put("nameGift", "name-art").put("avatarGift", "avatar-art")
                .put("emojiStatus", "status-art").put("owned", owned).put("subprofile", subprofile)
                .put("savedContact", savedContact).put("openToWork", false)
                .put("contextIds", new JSONArray(contexts));
        profile.put("privacy", new JSONObject().put("audience", "everyone")
                .put("contexts", new JSONArray(contexts)).put("wall", true).put("career", true)
                .put("spaces", true).put("mainLink", true).put("gifts", true));
        return profile;
    }

    static IdentityData.Gift gift(String id, String ownerId, boolean visible) {
        return new IdentityData.Gift(id, ownerId, "Gift " + id, "Author", "brand", id + "-art", visible, visible);
    }

    static SpaceGiftData.Product product(String id, boolean limited, int supply, int issued) throws JSONException {
        return new SpaceGiftData.Product(productJson(id, limited, supply, issued));
    }

    static JSONObject productJson(String id, boolean limited, int supply, int issued) throws JSONException {
        return new JSONObject().put("id", id).put("authorId", "brand")
                .put("author", "Author").put("name", "Gift " + id).put("caption", "")
                .put("art", id + "-art").put("limited", limited).put("supply", supply)
                .put("issued", issued).put("stars", 250);
    }
}

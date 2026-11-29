package dev.enodia.spaces.demo;

import android.content.Context;
import android.graphics.Color;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Space gift ownership and published collections from the pinned offline snapshot. */
final class SpaceGiftData {
    private static final String TELEGRAM_AUTHOR = "design";
    private static final int DEFAULT_TINT = 0xff91b5c2;
    private final Map<String, Product> products = new LinkedHashMap<>();
    private final Map<String, List<Collection>> collections = new LinkedHashMap<>();
    private final Map<String, Inventory> inventories = new LinkedHashMap<>();

    static SpaceGiftData load(Context context, String language) {
        String locale = "en".equals(language) ? "en" : "ru";
        try (InputStream input = context.getAssets().open("space-gifts/space-gifts-" + locale + ".json");
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) != -1) {
                bytes.write(buffer, 0, count);
            }
            return new SpaceGiftData(new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8)), locale);
        } catch (IOException | JSONException error) {
            throw new IllegalStateException("Invalid bundled space gifts: " + locale, error);
        }
    }

    private SpaceGiftData(JSONObject data, String locale) throws JSONException {
        if (data.getInt("schemaVersion") != 1 || !locale.equals(data.getString("language"))) {
            throw new JSONException("Unsupported gift data");
        }
        JSONArray designs = data.getJSONArray("products");
        for (int i = 0; i < designs.length(); i++) {
            Product product = new Product(designs.getJSONObject(i));
            if (products.put(product.id, product) != null) {
                throw new JSONException("Duplicate gift design: " + product.id);
            }
        }
        JSONArray groups = data.optJSONArray("collections");
        for (int i = 0; groups != null && i < groups.length(); i++) {
            JSONObject group = groups.getJSONObject(i);
            String spaceId = group.getString("spaceId");
            JSONArray releases = group.getJSONArray("releaseIds");
            List<Product> entries = new ArrayList<>(releases.length());
            for (int index = 0; index < releases.length(); index++) {
                String id = releases.getString(index);
                Product product = brandProduct(spaceId, id);
                if (product == null) {
                    throw new JSONException("Unknown collection gift: " + id);
                }
                entries.add(product);
            }
            collections.computeIfAbsent(spaceId, key -> new ArrayList<>())
                    .add(new Collection(group.getString("name"), entries));
        }
        JSONArray spaces = data.getJSONArray("spaces");
        for (int i = 0; i < spaces.length(); i++) {
            Inventory inventory = new Inventory(spaces.getJSONObject(i));
            if (inventories.put(inventory.id, inventory) != null) {
                throw new JSONException("Duplicate gift inventory: " + inventory.id);
            }
            for (Owned gift : inventory.owned) {
                if (!products.containsKey(gift.designId)) {
                    throw new JSONException("Unknown gift design: " + gift.designId);
                }
            }
        }
    }

    Inventory inventory(String id) {
        Inventory inventory = inventories.get(id);
        if (inventory == null) {
            throw new IllegalArgumentException("Unknown gift inventory: " + id);
        }
        return inventory;
    }

    Product product(String id) {
        Product product = products.get(id);
        if (product == null) {
            throw new IllegalArgumentException("Unknown gift design: " + id);
        }
        return product;
    }

    List<Product> telegramCatalogPreview() {
        return brand(TELEGRAM_AUTHOR);
    }

    Product telegramPreviewGift(String id) {
        return brandProduct(TELEGRAM_AUTHOR, id);
    }

    Product brandProduct(String spaceId, String id) {
        Product found = products.get(id);
        return found != null && spaceId.equals(found.authorId) ? found : null;
    }

    List<Product> brand(String spaceId) {
        List<Product> group = new ArrayList<>();
        List<Collection> published = collections.get(spaceId);
        if (published != null) {
            for (Collection collection : published) {
                group.addAll(collection.products);
            }
            return group;
        }
        for (Product design : products.values()) {
            if (spaceId.equals(design.authorId)) {
                group.add(design);
            }
        }
        return group;
    }

    List<Collection> collections(String spaceId) {
        List<Collection> groups = collections.get(spaceId);
        return groups == null ? Collections.emptyList() : Collections.unmodifiableList(groups);
    }

    int tintForArtwork(String artwork) {
        for (Product product : products.values()) {
            if (product.artwork.equals(artwork)) {
                return product.tint;
            }
        }
        return DEFAULT_TINT;
    }

    static final class Collection {
        final String name;
        final List<Product> products;

        Collection(String name, List<Product> products) {
            this.name = name;
            this.products = Collections.unmodifiableList(products);
        }
    }

    static final class Product {
        final String id, authorId, author, name, caption, artwork;
        final boolean limited;
        final int supply, issued, stars, tint;

        Product(JSONObject source) throws JSONException {
            id = source.getString("id");
            authorId = source.getString("authorId");
            author = source.getString("author");
            name = source.getString("name");
            caption = source.getString("caption");
            artwork = source.getString("art");
            String tintValue = source.optString("tint");
            tint = tintValue.isEmpty() ? DEFAULT_TINT : Color.parseColor(tintValue);
            limited = source.getBoolean("limited");
            supply = source.getInt("supply");
            issued = source.getInt("issued");
            stars = source.getInt("stars");
            if (issued < 0 || supply < 0 || stars < 0
                    || limited && (supply == 0 || issued > supply)) {
                throw new JSONException("Invalid gift terms: " + id);
            }
        }
    }

    static final class Inventory {
        final String id, initialAvatar, initialName;
        final List<Owned> owned;

        Inventory(JSONObject source) throws JSONException {
            id = source.getString("id");
            initialAvatar = source.getString("initialAvatar");
            initialName = source.getString("initialName");
            JSONArray array = source.getJSONArray("owned");
            List<Owned> entries = new ArrayList<>();
            Set<String> ids = new HashSet<>();
            for (int i = 0; i < array.length(); i++) {
                Owned item = new Owned(array.getJSONObject(i));
                if (!ids.add(item.id)) {
                    throw new JSONException("Duplicate owned gift: " + item.id);
                }
                entries.add(item);
            }
            if (!initialAvatar.isEmpty() && !ids.contains(initialAvatar)
                    || !initialName.isEmpty() && !ids.contains(initialName)) {
                throw new JSONException("Gift placement is outside inventory: " + id);
            }
            owned = Collections.unmodifiableList(entries);
        }

        Owned find(String giftId) {
            for (Owned item : owned) {
                if (item.id.equals(giftId)) {
                    return item;
                }
            }
            return null;
        }
    }

    static final class Owned {
        final String id, designId, sender;
        final boolean anonymous, visible, showcase;
        final int serial;

        Owned(JSONObject source) throws JSONException {
            id = source.getString("id");
            designId = source.getString("designId");
            sender = source.getString("sender");
            anonymous = source.getBoolean("anonymous");
            visible = source.getBoolean("visible");
            showcase = source.getBoolean("showcase");
            serial = source.getInt("serial");
        }
    }
}

package dev.enodia.spaces.demo;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.*;

public class SpaceGiftDataTest {
    @Test
    public void negativeGiftTermsAreRejectedBeforeClaimsArePossible() throws Exception {
        for (String field : new String[] {"issued", "supply", "stars"}) {
            JSONObject product = ModelFixtures.productJson("invalid", false, 10, 0).put(field, -1);
            assertThrows(JSONException.class, () -> new SpaceGiftData.Product(product));
        }
    }

    @Test
    public void finiteEditionsCannotHaveZeroSupplyOrOverIssue() {
        assertThrows(JSONException.class, () -> ModelFixtures.product("empty", true, 0, 0));
        assertThrows(JSONException.class, () -> ModelFixtures.product("overissued", true, 10, 11));
    }

    @Test
    public void soldOutEditionIsValidAndCannotBeClaimedAgain() throws Exception {
        SpaceGiftData.Product product = ModelFixtures.product("sold-out", true, 10, 10);
        SpaceGiftSession session = new SpaceGiftSession();
        assertEquals(0, session.remaining(product));
        assertNull(session.claim(product, claim -> {
            fail("Sold-out gift cannot be delivered");
            return true;
        }));
    }

    @Test
    public void duplicateOwnedIdsCannotMakeDecorationsAmbiguous() throws Exception {
        JSONObject inventory = inventory("", "", owned("same"), owned("same"));
        assertThrows(JSONException.class, () -> new SpaceGiftData.Inventory(inventory));
    }

    @Test
    public void initialDecorationsMustBelongToTheSameInventory() throws Exception {
        for (String placement : new String[] {"initialAvatar", "initialName"}) {
            JSONObject inventory = inventory("", "", owned("own")).put(placement, "foreign");
            assertThrows(JSONException.class, () -> new SpaceGiftData.Inventory(inventory));
        }
        SpaceGiftData.Inventory valid = new SpaceGiftData.Inventory(inventory("own", "own", owned("own")));
        assertEquals("own", valid.find(valid.initialAvatar).id);
        assertEquals("own", valid.find(valid.initialName).id);
        assertNull(valid.find("foreign"));
    }

    @Test
    public void inventoryMayHaveNoGiftsOrDecorations() throws Exception {
        SpaceGiftData.Inventory inventory = new SpaceGiftData.Inventory(inventory("", ""));
        assertTrue(inventory.owned.isEmpty());
        assertEquals("", inventory.initialAvatar);
        assertEquals("", inventory.initialName);
    }

    private static JSONObject inventory(String avatar, String name, JSONObject... gifts) throws JSONException {
        return new JSONObject().put("id", "brand").put("initialAvatar", avatar).put("initialName", name)
                .put("owned", new JSONArray(gifts));
    }

    private static JSONObject owned(String id) throws JSONException {
        return new JSONObject().put("id", id).put("designId", "design").put("sender", "Demo")
                .put("anonymous", false).put("visible", true).put("showcase", true).put("serial", 1);
    }
}

package dev.enodia.spaces.demo;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

import dev.enodia.spaces.ui.gifts.GiftScreens;

final class SpaceGiftSession {
    static final class Display {
        final Map<String, Boolean> featured = new HashMap<>();
        String avatarId;
        String nameId;
        int scroll;

        Display(SpaceGiftData.Inventory inventory) {
            avatarId = inventory.initialAvatar;
            nameId = inventory.initialName;
        }

        boolean showcased(SpaceGiftData.Owned owned) {
            return featured.getOrDefault(owned.id, owned.showcase);
        }

        boolean visible(SpaceGiftData.Owned owned) {
            return featured.getOrDefault(owned.id, owned.visible);
        }

        void place(SpaceGiftData.Owned owned, GiftScreens.Placement placement, boolean enabled) {
            String id = owned.id;
            switch (placement) {
                case SHOWCASE:
                    featured.put(id, enabled);
                    break;
                case AVATAR:
                    if (enabled || avatarId.equals(id)) {
                        avatarId = enabled ? id : "";
                    }
                    break;
                case NAME:
                    if (enabled || nameId.equals(id)) {
                        nameId = enabled ? id : "";
                    }
                    break;
            }
        }
    }

    static final class Claim {
        final String id;
        final String productId;
        final int serial;

        Claim(String id, String productId, int serial) {
            this.id = id;
            this.productId = productId;
            this.serial = serial;
        }
    }

    private final Map<String, Display> displays = new HashMap<>();
    private final Map<String, Integer> claimsPerProduct = new HashMap<>();
    private final Map<String, Claim> receipts = new HashMap<>();

    Display display(SpaceGiftData.Inventory inventory) {
        return displays.computeIfAbsent(inventory.id, key -> new Display(inventory));
    }

    int remaining(SpaceGiftData.Product product) {
        return product.limited
                ? product.supply - product.issued - claimsPerProduct.getOrDefault(product.id, 0) : -1;
    }

    Claim receipt(String id) {
        return receipts.get(id);
    }

    /**
     * Copies an offline item into the shared profile collection before spending one local edition slot.
     * No credits or external purchases are involved.
     */
    Claim claim(SpaceGiftData.Product product, Predicate<Claim> addToProfile) {
        if (product.limited && remaining(product) <= 0) {
            return null;
        }
        int count = claimsPerProduct.getOrDefault(product.id, 0) + 1;
        int serial = product.limited ? product.issued + count : 0;
        String id = "gift-local-claim-" + product.id + "-" + count;
        Claim claim = new Claim(id, product.id, serial);
        if (!addToProfile.test(claim)) {
            return null;
        }
        claimsPerProduct.put(product.id, count);
        receipts.put(id, claim);
        return claim;
    }
}

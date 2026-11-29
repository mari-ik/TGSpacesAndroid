package dev.enodia.spaces.demo;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;

public class SpaceGiftSessionTest {
    @Test
    public void failedProfileDeliveryDoesNotSpendEditionOrCreateReceipt() throws Exception {
        SpaceGiftSession session = new SpaceGiftSession();
        SpaceGiftData.Product product = ModelFixtures.product("edition", true, 300, 299);
        assertNull(session.claim(product, claim -> false));
        assertEquals(1, session.remaining(product));
        assertNull(session.receipt("gift-local-claim-edition-1"));

        SpaceGiftSession.Claim delivered = session.claim(product, claim -> true);
        assertNotNull(delivered);
        assertEquals(300, delivered.serial);
        assertSame(delivered, session.receipt(delivered.id));
        assertEquals(0, session.remaining(product));
    }

    @Test
    public void soldOutEditionCannotReachDeliveryCallback() throws Exception {
        SpaceGiftSession session = new SpaceGiftSession();
        SpaceGiftData.Product product = ModelFixtures.product("edition", true, 1, 1);
        AtomicBoolean called = new AtomicBoolean();
        assertNull(session.claim(product, claim -> {
            called.set(true);
            return true;
        }));
        assertFalse(called.get());
        assertEquals(0, session.remaining(product));
    }

    @Test
    public void separateProductsKeepIndependentUniqueSerialsAndDeliveryIds() throws Exception {
        SpaceGiftSession session = new SpaceGiftSession();
        SpaceGiftData.Product first = ModelFixtures.product("first", true, 10, 8);
        SpaceGiftData.Product second = ModelFixtures.product("second", true, 10, 8);
        Set<String> delivered = new HashSet<>();
        SpaceGiftSession.Claim a = session.claim(first, claim -> delivered.add(claim.id));
        SpaceGiftSession.Claim b = session.claim(second, claim -> delivered.add(claim.id));
        SpaceGiftSession.Claim c = session.claim(first, claim -> delivered.add(claim.id));

        assertEquals(9, a.serial);
        assertEquals(9, b.serial);
        assertEquals(10, c.serial);
        assertEquals(3, delivered.size());
        assertEquals(0, session.remaining(first));
        assertEquals(1, session.remaining(second));
    }

    @Test
    public void unlimitedProductsHaveNoInventedEditionNumber() throws Exception {
        SpaceGiftSession session = new SpaceGiftSession();
        SpaceGiftData.Product product = ModelFixtures.product("unlimited", false, 0, 0);
        SpaceGiftSession.Claim first = session.claim(product, claim -> true);
        SpaceGiftSession.Claim second = session.claim(product, claim -> true);

        assertEquals(-1, session.remaining(product));
        assertEquals(0, first.serial);
        assertEquals(0, second.serial);
        assertNotEquals(first.id, second.id);
    }
}

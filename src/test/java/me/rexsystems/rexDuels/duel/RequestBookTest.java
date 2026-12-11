package me.rexsystems.rexDuels.duel;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestBookTest {

    private static final UUID ALEX = UUID.randomUUID();
    private static final UUID SAM = UUID.randomUUID();
    private static final UUID KIM = UUID.randomUUID();

    private static DuelRequest request(UUID from, UUID to, long created, long ttl) {
        return new DuelRequest(from, "from", to, "to", "sword", BigDecimal.ZERO, created, created + ttl);
    }

    @Test
    void newRequestReplacesOldOneToSamePlayer() {
        RequestBook book = new RequestBook();
        book.put(request(ALEX, SAM, 0, 1000));
        book.put(new DuelRequest(ALEX, "a", SAM, "s", "archer", BigDecimal.TEN, 10, 1010));
        assertEquals(1, book.size());
        assertEquals("archer", book.get(ALEX, SAM, 20).kitId());
    }

    @Test
    void incomingIsNewestFirstAndSkipsExpired() {
        RequestBook book = new RequestBook();
        book.put(request(ALEX, SAM, 0, 100));
        book.put(request(KIM, SAM, 50, 1000));
        List<DuelRequest> incoming = book.incoming(SAM, 60);
        assertEquals(2, incoming.size());
        assertEquals(KIM, incoming.get(0).sender());
        assertEquals(1, book.incoming(SAM, 200).size());
        assertNull(book.get(ALEX, SAM, 200));
    }

    @Test
    void expireRemovesOnlyOldRequests() {
        RequestBook book = new RequestBook();
        book.put(request(ALEX, SAM, 0, 100));
        book.put(request(KIM, SAM, 0, 500));
        List<DuelRequest> expired = book.expire(100);
        assertEquals(1, expired.size());
        assertEquals(ALEX, expired.get(0).sender());
        assertNotNull(book.get(KIM, SAM, 100));
    }

    @Test
    void removeAllDropsBothDirections() {
        RequestBook book = new RequestBook();
        book.put(request(ALEX, SAM, 0, 1000));
        book.put(request(KIM, ALEX, 0, 1000));
        book.put(request(KIM, SAM, 0, 1000));
        assertEquals(2, book.removeAll(ALEX).size());
        assertEquals(1, book.size());
        assertTrue(book.outgoing(ALEX, 0).isEmpty());
    }
}

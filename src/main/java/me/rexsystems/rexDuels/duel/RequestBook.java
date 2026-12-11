package me.rexsystems.rexDuels.duel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Holds pending duel requests. One request per sender and target pair; a new one replaces the old.
 * Every method takes the current time so the class can be tested without a clock.
 */
public final class RequestBook {

    private final Map<Key, DuelRequest> requests = new LinkedHashMap<>();

    private record Key(UUID sender, UUID target) {
    }

    public synchronized void put(DuelRequest request) {
        Key key = new Key(request.sender(), request.target());
        requests.remove(key);
        requests.put(key, request);
    }

    public synchronized DuelRequest get(UUID sender, UUID target, long now) {
        DuelRequest request = requests.get(new Key(sender, target));
        return request == null || request.expired(now) ? null : request;
    }

    /**
     * @return requests sent to {@code target}, newest first.
     */
    public synchronized List<DuelRequest> incoming(UUID target, long now) {
        List<DuelRequest> found = new ArrayList<>();
        for (DuelRequest request : requests.values()) {
            if (request.target().equals(target) && !request.expired(now)) {
                found.add(request);
            }
        }
        found.sort(Comparator.comparingLong(DuelRequest::createdAt).reversed());
        return found;
    }

    /**
     * @return requests sent by {@code sender}, newest first.
     */
    public synchronized List<DuelRequest> outgoing(UUID sender, long now) {
        List<DuelRequest> found = new ArrayList<>();
        for (DuelRequest request : requests.values()) {
            if (request.sender().equals(sender) && !request.expired(now)) {
                found.add(request);
            }
        }
        found.sort(Comparator.comparingLong(DuelRequest::createdAt).reversed());
        return found;
    }

    public synchronized DuelRequest remove(UUID sender, UUID target) {
        return requests.remove(new Key(sender, target));
    }

    /**
     * Drops every request sent by or to {@code player}.
     */
    public synchronized List<DuelRequest> removeAll(UUID player) {
        List<DuelRequest> removed = new ArrayList<>();
        Iterator<DuelRequest> it = requests.values().iterator();
        while (it.hasNext()) {
            DuelRequest request = it.next();
            if (request.involves(player)) {
                removed.add(request);
                it.remove();
            }
        }
        return removed;
    }

    /**
     * Removes and returns requests whose time ran out.
     */
    public synchronized List<DuelRequest> expire(long now) {
        List<DuelRequest> expired = new ArrayList<>();
        Iterator<DuelRequest> it = requests.values().iterator();
        while (it.hasNext()) {
            DuelRequest request = it.next();
            if (request.expired(now)) {
                expired.add(request);
                it.remove();
            }
        }
        return expired;
    }

    public synchronized int size() {
        return requests.size();
    }

    public synchronized void clear() {
        requests.clear();
    }
}

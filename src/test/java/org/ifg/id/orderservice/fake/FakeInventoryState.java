package org.ifg.id.orderservice.fake;

import jakarta.inject.Singleton;

import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;


@Singleton
public class FakeInventoryState {

    public static final long SLOW_DELAY_MS = 1500;

    public enum Behaviour { OK, SLOW, SERVER_ERROR, SERVICE_UNAVAILABLE, BAD_REQUEST, NOT_FOUND }

    private final Map<String, Queue<Behaviour>> scripts = new ConcurrentHashMap<>();
    private final Map<String, Behaviour> defaults = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> calls = new ConcurrentHashMap<>();

    /** Answers the given behaviours in order, then {@code then} for every later call. */
    public void script(String id, List<Behaviour> firstCalls, Behaviour then) {
        scripts.put(id, new ConcurrentLinkedQueue<>(firstCalls));
        defaults.put(id, then);
        calls.put(id, new AtomicInteger());
    }

    public void always(String id, Behaviour behaviour) {
        script(id, List.of(), behaviour);
    }

    Behaviour nextCall(String id) {
        calls.computeIfAbsent(id, k -> new AtomicInteger()).incrementAndGet();
        Behaviour next = scripts.getOrDefault(id, new ConcurrentLinkedQueue<>()).poll();
        return next != null ? next : defaults.getOrDefault(id, Behaviour.OK);
    }

    public int calls(String id) {
        AtomicInteger count = calls.get(id);
        return count == null ? 0 : count.get();
    }
}

package com.example.miniredis;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

final class RedisStore {
    private static final class Entry {
        final byte[] value;
        final long expiresAtMillis;

        Entry(byte[] value, long expiresAtMillis) {
            this.value = value;
            this.expiresAtMillis = expiresAtMillis;
        }

        boolean isExpired() {
            return expiresAtMillis > 0 && System.currentTimeMillis() >= expiresAtMillis;
        }
    }

    private final ConcurrentHashMap<String, Entry> map = new ConcurrentHashMap<>();
    private ScheduledExecutorService reaper;

    void set(String key, byte[] value) {
        map.put(key, new Entry(value, 0));
    }

    void setWithTtl(String key, byte[] value, long ttlMillis) {
        map.put(key, new Entry(value, System.currentTimeMillis() + ttlMillis));
    }

    byte[] get(String key) {
        Entry entry = map.get(key);
        if (entry == null) return null;
        if (entry.isExpired()) {
            map.remove(key, entry);
            return null;
        }
        return entry.value;
    }

    boolean delete(String key) {
        return map.remove(key) != null;
    }

    boolean exists(String key) {
        return get(key) != null;
    }

    void startExpiryReaper() {
        if (reaper != null) return;
        reaper = Executors.newSingleThreadScheduledExecutor();
        reaper.scheduleAtFixedRate(() -> {
            for (String key : map.keySet()) {
                Entry entry = map.get(key);
                if (entry != null && entry.isExpired()) {
                    map.remove(key, entry);
                }
            }
        }, 1, 1, TimeUnit.SECONDS);
    }
}

package com.example.miniredis;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class RedisStoreTest {
    @Test
    void storesAndDeletesValues() {
        RedisStore store = new RedisStore();
        store.set("name", bytes("Alice"));
        assertEquals("Alice", text(store.get("name")));
        assertTrue(store.exists("name"));
        assertTrue(store.delete("name"));
        assertFalse(store.exists("name"));
    }

    @Test
    void expiresValues() throws InterruptedException {
        RedisStore store = new RedisStore();
        store.setWithTtl("temporary", bytes("hello"), 30);
        Thread.sleep(50);
        assertNull(store.get("temporary"));
    }

    private static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private static String text(byte[] value) {
        return new String(value, StandardCharsets.UTF_8);
    }
}

package com.example.miniredis;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class CommandProcessorTest {
    @Test
    void supportsSetAndGet() {
        RedisStore store = new RedisStore();
        assertEquals("+OK\r\n", response(store, "SET", "name", "Mini Redis"));
        assertEquals("$10\r\nMini Redis\r\n", response(store, "GET", "name"));
    }

    @Test
    void supportsPingAndEcho() {
        RedisStore store = new RedisStore();
        assertEquals("+PONG\r\n", response(store, "PING"));
        assertEquals("$5\r\nhello\r\n", response(store, "ECHO", "hello"));
    }

    @Test
    void supportsTtlOptions() throws InterruptedException {
        RedisStore store = new RedisStore();
        assertEquals("+OK\r\n", response(store, "SET", "temp", "x", "PX", "20"));
        Thread.sleep(30);
        assertEquals("$-1\r\n", response(store, "GET", "temp"));
    }

    private static String response(RedisStore store, String... args) {
        List<byte[]> command = java.util.Arrays.stream(args)
                .map(s -> s.getBytes(StandardCharsets.UTF_8))
                .toList();
        return new String(CommandProcessor.process(store, command), StandardCharsets.UTF_8);
    }
}

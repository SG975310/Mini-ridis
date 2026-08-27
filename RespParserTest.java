package com.example.miniredis;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class RespParserTest {
    @Test
    void parsesPingCommand() {
        ByteBuffer buffer = ByteBuffer.wrap("*1\r\n$4\r\nPING\r\n".getBytes(StandardCharsets.US_ASCII));
        List<byte[]> command = RespParser.tryParseCommand(buffer);
        assertNotNull(command);
        assertEquals("PING", new String(command.get(0), StandardCharsets.US_ASCII));
    }

    @Test
    void returnsNullForIncompleteFrame() {
        ByteBuffer buffer = ByteBuffer.wrap("*2\r\n$4\r\nPING\r\n$4\r\n".getBytes(StandardCharsets.US_ASCII));
        assertNull(RespParser.tryParseCommand(buffer));
    }
}

package com.example.miniredis;

import java.nio.charset.StandardCharsets;
import java.util.List;

final class CommandProcessor {
    private static final byte[] CRLF = "\r\n".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] NIL_BULK = "$-1\r\n".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] EMPTY_ARRAY_CMD_ERROR = encodeError("ERR empty command");

    private CommandProcessor() {}

    static byte[] process(RedisStore store, List<byte[]> args) {
        if (args == null || args.isEmpty()) return EMPTY_ARRAY_CMD_ERROR;
        String cmd = new String(args.get(0), StandardCharsets.US_ASCII).toUpperCase();
        try {
            return switch (cmd) {
                case "PING" -> args.size() >= 2
                        ? encodeBulkString(args.get(1))
                        : encodeSimpleString("PONG");
                case "ECHO" -> args.size() != 2
                        ? encodeError("ERR wrong number of arguments for 'echo' command")
                        : encodeBulkString(args.get(1));
                case "SET" -> handleSet(store, args);
                case "GET" -> handleGet(store, args);
                case "DEL" -> handleDel(store, args);
                case "EXISTS" -> handleExists(store, args);
                case "COMMAND" -> encodeSimpleString("OK");
                default -> encodeError("ERR unknown command '" + cmd + "'");
            };
        } catch (Exception e) {
            return encodeError("ERR " + e.getMessage());
        }
    }

    private static byte[] handleGet(RedisStore store, List<byte[]> args) {
        if (args.size() != 2) {
            return encodeError("ERR wrong number of arguments for 'get' command");
        }
        byte[] value = store.get(new String(args.get(1), StandardCharsets.UTF_8));
        return value == null ? NIL_BULK : encodeBulkString(value);
    }

    private static byte[] handleDel(RedisStore store, List<byte[]> args) {
        if (args.size() < 2) {
            return encodeError("ERR wrong number of arguments for 'del' command");
        }
        int deleted = 0;
        for (int i = 1; i < args.size(); i++) {
            if (store.delete(new String(args.get(i), StandardCharsets.UTF_8))) deleted++;
        }
        return encodeInteger(deleted);
    }

    private static byte[] handleExists(RedisStore store, List<byte[]> args) {
        if (args.size() < 2) {
            return encodeError("ERR wrong number of arguments for 'exists' command");
        }
        int count = 0;
        for (int i = 1; i < args.size(); i++) {
            if (store.exists(new String(args.get(i), StandardCharsets.UTF_8))) count++;
        }
        return encodeInteger(count);
    }

    private static byte[] handleSet(RedisStore store, List<byte[]> args) {
        if (args.size() < 3) {
            return encodeError("ERR wrong number of arguments for 'set' command");
        }
        String key = new String(args.get(1), StandardCharsets.UTF_8);
        byte[] value = args.get(2);
        Long ttlMillis = null;
        for (int i = 3; i < args.size(); i++) {
            String option = new String(args.get(i), StandardCharsets.US_ASCII).toUpperCase();
            if ((option.equals("EX") || option.equals("PX")) && i + 1 < args.size()) {
                long amount = Long.parseLong(new String(args.get(++i), StandardCharsets.US_ASCII));
                ttlMillis = option.equals("EX") ? amount * 1000L : amount;
            }
        }
        if (ttlMillis != null) store.setWithTtl(key, value, ttlMillis);
        else store.set(key, value);
        return encodeSimpleString("OK");
    }

    private static byte[] encodeSimpleString(String s) {
        return ("+" + s + "\r\n").getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] encodeError(String s) {
        return ("-" + s + "\r\n").getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] encodeInteger(long value) {
        return (":" + value + "\r\n").getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] encodeBulkString(byte[] data) {
        byte[] header = ("$" + data.length + "\r\n").getBytes(StandardCharsets.US_ASCII);
        byte[] result = new byte[header.length + data.length + CRLF.length];
        System.arraycopy(header, 0, result, 0, header.length);
        System.arraycopy(data, 0, result, header.length, data.length);
        System.arraycopy(CRLF, 0, result, header.length + data.length, CRLF.length);
        return result;
    }
}

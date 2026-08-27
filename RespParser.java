package com.example.miniredis;

import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

final class RespParser {
    private RespParser() {}

    static List<byte[]> tryParseCommand(ByteBuffer buf) {
        if (!buf.hasRemaining()) return null;
        buf.mark();
        try {
            byte type = buf.get();
            if (type != '*') {
                skipLine(buf);
                return new ArrayList<>();
            }

            Integer arrayLen = readInteger(buf);
            if (arrayLen == null) {
                buf.reset();
                return null;
            }

            List<byte[]> args = new ArrayList<>();
            for (int i = 0; i < arrayLen; i++) {
                if (!buf.hasRemaining()) {
                    buf.reset();
                    return null;
                }
                byte bulkType = buf.get();
                if (bulkType != '$') {
                    buf.reset();
                    return null;
                }
                Integer len = readInteger(buf);
                if (len == null) {
                    buf.reset();
                    return null;
                }
                if (len == -1) {
                    args.add(null);
                    continue;
                }
                if (buf.remaining() < len + 2) {
                    buf.reset();
                    return null;
                }
                byte[] data = new byte[len];
                buf.get(data);
                byte cr = buf.get();
                byte lf = buf.get();
                if (cr != '\r' || lf != '\n') {
                    buf.reset();
                    return null;
                }
                args.add(data);
            }
            return args;
        } catch (BufferUnderflowException e) {
            buf.reset();
            return null;
        }
    }

    private static Integer readInteger(ByteBuffer buf) {
        StringBuilder sb = new StringBuilder();
        boolean sawCr = false;
        while (buf.hasRemaining()) {
            byte b = buf.get();
            if (b == '\r') {
                sawCr = true;
                continue;
            }
            if (b == '\n') {
                if (sawCr) {
                    try {
                        return Integer.parseInt(sb.toString());
                    } catch (NumberFormatException e) {
                        return null;
                    }
                }
                return null;
            }
            sb.append((char) b);
        }
        return null;
    }

    private static void skipLine(ByteBuffer buf) {
        while (buf.hasRemaining()) {
            if (buf.get() == '\n') return;
        }
    }
}

package com.example.miniredis;

import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

final class ClientConnection {
    private final SocketChannel channel;
    private ByteBuffer inputAccumulator = ByteBuffer.allocate(4096);
    private final ArrayDeque<ByteBuffer> outputQueue = new ArrayDeque<>();
    private final Object outputLock = new Object();

    ClientConnection(SocketChannel channel) {
        this.channel = channel;
    }

    void appendInput(ByteBuffer data) {
        if (inputAccumulator.remaining() < data.remaining()) {
            int newCapacity = Math.max(
                    inputAccumulator.capacity() * 2,
                    inputAccumulator.position() + data.remaining());
            ByteBuffer bigger = ByteBuffer.allocate(newCapacity);
            inputAccumulator.flip();
            bigger.put(inputAccumulator);
            inputAccumulator = bigger;
        }
        inputAccumulator.put(data);
    }

    List<List<byte[]>> drainCompleteCommands() {
        List<List<byte[]>> commands = new ArrayList<>();
        inputAccumulator.flip();
        int startMark = inputAccumulator.position();

        while (true) {
            inputAccumulator.mark();
            List<byte[]> command = RespParser.tryParseCommand(inputAccumulator);
            if (command == null) {
                inputAccumulator.reset();
                break;
            }
            commands.add(command);
            startMark = inputAccumulator.position();
        }

        inputAccumulator.position(startMark);
        ByteBuffer remainder = ByteBuffer.allocate(
                Math.max(4096, inputAccumulator.remaining() * 2));
        remainder.put(inputAccumulator);
        inputAccumulator = remainder;
        return commands;
    }

    void enqueueOutput(ByteBuffer data) {
        synchronized (outputLock) {
            outputQueue.addLast(data);
        }
    }

    ByteBuffer peekOutput() {
        synchronized (outputLock) {
            return outputQueue.peekFirst();
        }
    }

    void pollOutput() {
        synchronized (outputLock) {
            outputQueue.pollFirst();
        }
    }
}

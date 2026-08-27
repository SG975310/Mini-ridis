package com.example.miniredis;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class RedisServer {
    private static final int DEFAULT_PORT = 6379;
    private static final int READ_BUFFER_SIZE = 8192;

    private final Selector selector;
    private final ServerSocketChannel serverChannel;
    private final ExecutorService workerPool;
    private final RedisStore store = new RedisStore();

    public RedisServer(int port) throws IOException {
        selector = Selector.open();
        serverChannel = ServerSocketChannel.open();
        serverChannel.bind(new InetSocketAddress(port));
        serverChannel.configureBlocking(false);
        serverChannel.register(selector, SelectionKey.OP_ACCEPT);
        workerPool = Executors.newFixedThreadPool(
                Math.max(4, Runtime.getRuntime().availableProcessors() * 2));
        store.startExpiryReaper();
    }

    public void run() {
        while (true) {
            try {
                selector.select();
            } catch (IOException e) {
                continue;
            }

            Set<SelectionKey> keys = selector.selectedKeys();
            Iterator<SelectionKey> it = keys.iterator();
            while (it.hasNext()) {
                SelectionKey key = it.next();
                it.remove();
                try {
                    if (!key.isValid()) continue;
                    if (key.isAcceptable()) handleAccept(key);
                    else if (key.isReadable()) handleRead(key);
                    else if (key.isWritable()) handleWrite(key);
                } catch (IOException e) {
                    closeChannel(key);
                }
            }
        }
    }

    private void handleAccept(SelectionKey key) throws IOException {
        ServerSocketChannel server = (ServerSocketChannel) key.channel();
        SocketChannel client = server.accept();
        if (client == null) return;
        client.configureBlocking(false);
        client.socket().setTcpNoDelay(true);
        ClientConnection conn = new ClientConnection(client);
        client.register(selector, SelectionKey.OP_READ, conn);
    }

    private void handleRead(SelectionKey key) throws IOException {
        SocketChannel client = (SocketChannel) key.channel();
        ClientConnection conn = (ClientConnection) key.attachment();
        ByteBuffer buf = ByteBuffer.allocate(READ_BUFFER_SIZE);
        int bytesRead;
        try {
            bytesRead = client.read(buf);
        } catch (IOException e) {
            closeChannel(key);
            return;
        }
        if (bytesRead == -1) {
            closeChannel(key);
            return;
        }
        if (bytesRead == 0) return;

        buf.flip();
        conn.appendInput(buf);
        List<List<byte[]>> commands = conn.drainCompleteCommands();
        if (commands.isEmpty()) return;

        key.interestOps(0);
        workerPool.submit(() -> {
            List<ByteBuffer> outputs = new ArrayList<>();
            for (List<byte[]> cmd : commands) {
                outputs.add(ByteBuffer.wrap(CommandProcessor.process(store, cmd)));
            }
            int total = outputs.stream().mapToInt(ByteBuffer::remaining).sum();
            ByteBuffer out = ByteBuffer.allocate(total);
            outputs.forEach(out::put);
            out.flip();
            conn.enqueueOutput(out);
            selector.wakeup();
            try {
                key.interestOps(SelectionKey.OP_READ | SelectionKey.OP_WRITE);
            } catch (Exception ignored) {
                // Key may have been cancelled if the client disconnected.
            }
        });
    }

    private void handleWrite(SelectionKey key) throws IOException {
        SocketChannel client = (SocketChannel) key.channel();
        ClientConnection conn = (ClientConnection) key.attachment();
        ByteBuffer pending = conn.peekOutput();
        while (pending != null) {
            client.write(pending);
            if (pending.hasRemaining()) return;
            conn.pollOutput();
            pending = conn.peekOutput();
        }
        key.interestOps(SelectionKey.OP_READ);
    }

    private void closeChannel(SelectionKey key) {
        try {
            key.channel().close();
        } catch (IOException ignored) {
        }
        key.cancel();
    }

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        new RedisServer(port).run();
    }
}

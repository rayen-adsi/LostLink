package com.lostlink.chat.server;

import com.lostlink.chat.dao.ChatDAO;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class ChatServer {

    private static final int MAX_CLIENTS = 200;

    private final int port;
    private final ChatDAO dao = new ChatDAO();
    private final ConnectionRegistry registry = new ConnectionRegistry();
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private final AtomicInteger active = new AtomicInteger();
    private volatile ServerSocket serverSocket;

    public ChatServer(int port) {
        this.port = port;
    }

    /** Blocks: accepts connections until stop() is called. */
    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        System.out.println("[Chat] Serveur de messagerie en écoute sur le port " + port);

        while (!serverSocket.isClosed()) {
            Socket socket;
            try {
                socket = serverSocket.accept();
            } catch (IOException e) {
                if (serverSocket.isClosed()) {
                    break;
                }
                System.err.println("[Chat] Erreur d'acceptation : " + e.getMessage());
                continue;
            }

            if (active.incrementAndGet() > MAX_CLIENTS) {
                active.decrementAndGet();
                reject(socket);
                continue;
            }
            pool.execute(() -> {
                try {
                    new ClientHandler(socket, dao, registry).run();
                } finally {
                    active.decrementAndGet();
                }
            });
        }
    }

    public void stop() {
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
            // nothing more to do
        }
        pool.shutdownNow();
    }

    private void reject(Socket socket) {
        try {
            socket.getOutputStream().write("ERR Serveur plein, réessayez plus tard.\n".getBytes(StandardCharsets.UTF_8));
            socket.close();
        } catch (IOException ignored) {
            // nothing more to do
        }
    }
}
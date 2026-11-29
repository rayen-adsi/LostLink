package com.lostlink.chat.server;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

class ConnectionRegistry {

    private final Map<Long, Set<ClientHandler>> byUser = new ConcurrentHashMap<>();

    void add(long userId, ClientHandler handler) {
        byUser.computeIfAbsent(userId, k -> new CopyOnWriteArraySet<>()).add(handler);
    }

    void remove(long userId, ClientHandler handler) {
        byUser.computeIfPresent(userId, (k, handlers) -> {
            handlers.remove(handler);
            return handlers.isEmpty() ? null : handlers;
        });
    }

    /** Sends a line to every open connection of this user (nobody connected = nothing happens). */
    void sendTo(long userId, String line) {
        Set<ClientHandler> handlers = byUser.get(userId);
        if (handlers != null) {
            for (ClientHandler handler : handlers) {
                handler.send(line);
            }
        }
    }
}
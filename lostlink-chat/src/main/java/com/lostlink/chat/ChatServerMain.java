package com.lostlink.chat;

import com.lostlink.chat.config.ChatConfig;
import com.lostlink.chat.db.ChatDatabase;
import com.lostlink.chat.server.ChatServer;

import java.sql.Connection;

public class ChatServerMain {

    public static void main(String[] args) throws Exception {
        try (Connection c = ChatDatabase.getConnection()) {
            System.out.println("[Chat] MySQL OK");
        }

        ChatServer server = new ChatServer(ChatConfig.getInt("chat.port"));
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        server.start();
    }
}
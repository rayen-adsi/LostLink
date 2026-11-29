package com.lostlink.chat.db;

import com.lostlink.chat.config.ChatConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ChatDatabase {

    private ChatDatabase() {}

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                ChatConfig.get("db.url"),
                ChatConfig.get("db.user"),
                ChatConfig.get("db.password"));
    }
}
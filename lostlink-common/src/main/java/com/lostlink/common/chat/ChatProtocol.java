package com.lostlink.common.chat;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** The words of the chat language, shared by the chat server and the client. */
public final class ChatProtocol {

    private ChatProtocol() {}

    public static final int DEFAULT_PORT = 5555;
    public static final int MAX_MESSAGE_LENGTH = 1000;
    public static final int MAX_LINE_LENGTH = 1200;

    // Client -> server
    public static final String AUTH = "AUTH";
    public static final String HISTORY = "HISTORY";
    public static final String SEND = "SEND";
    public static final String QUIT = "QUIT";

    // Server -> client
    public static final String OK = "OK";
    public static final String ERR = "ERR";
    public static final String MSG = "MSG";
    public static final String HISTORY_END = "HISTORY_END";

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    public static String formatTime(LocalDateTime time) {
        return time.format(TIME);
    }

    public static LocalDateTime parseTime(String text) {
        return LocalDateTime.parse(text, TIME);
    }
}
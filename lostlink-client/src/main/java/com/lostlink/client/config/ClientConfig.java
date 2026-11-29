package com.lostlink.client.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class ClientConfig {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = ClientConfig.class.getClassLoader().getResourceAsStream("client.properties")) {
            if (in != null) {
                PROPS.load(in);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private ClientConfig() {}

    public static String rmiHost() {
        return PROPS.getProperty("rmi.host", "localhost").trim();
    }

    public static int rmiPort() {
        return Integer.parseInt(PROPS.getProperty("rmi.port", "1099").trim());
    }

    /** By default the chat server runs on the same machine as the main server. */
    public static String chatHost() {
        return PROPS.getProperty("chat.host", rmiHost()).trim();
    }

    public static int chatPort() {
        return Integer.parseInt(PROPS.getProperty("chat.port", "5555").trim());
    }
}
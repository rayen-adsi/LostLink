package com.lostlink.chat.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class ChatConfig {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = ChatConfig.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (in == null) {
                throw new IllegalStateException(
                        "config.properties introuvable : copie config.properties.example et renseigne ton mot de passe MySQL.");
            }
            PROPS.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de lire config.properties", e);
        }
    }

    private ChatConfig() {}

    public static String get(String key) {
        String value = PROPS.getProperty(key);
        if (value == null) {
            throw new IllegalStateException("Clé manquante dans config.properties : " + key);
        }
        return value.trim();
    }

    public static int getInt(String key) {
        return Integer.parseInt(get(key));
    }
}
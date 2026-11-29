package com.lostlink.client.service;

import com.lostlink.common.dto.LoginResult;
import com.lostlink.common.dto.UserDTO;

public final class Session {

    private static String token;
    private static UserDTO user;

    private Session() {}

    public static void start(LoginResult result) {
        token = result.token();
        user = result.user();
    }

    public static String token() { return token; }

    public static UserDTO user() { return user; }

    /** Called after the profile was changed on the server. */
    public static void updateUser(UserDTO updated) {
        user = updated;
    }

    public static void clear() {
        token = null;
        user = null;
    }
}
package com.lostlink.server.security;

import com.lostlink.common.exception.LostLinkException;
import com.lostlink.server.dao.SessionDAO;

import java.sql.SQLException;

public class SessionManager {

    private final SessionDAO sessionDAO;

    public SessionManager(SessionDAO sessionDAO) {
        this.sessionDAO = sessionDAO;
    }

    /** Returns the id of the logged-in user, or throws if the token is invalid or expired. */
    public long requireUserId(String token) throws LostLinkException {
        if (token == null || token.isBlank()) {
            throw new LostLinkException("Session invalide. Veuillez vous reconnecter.");
        }
        try {
            return sessionDAO.findUserId(token)
                    .orElseThrow(() -> new LostLinkException("Session expirée. Veuillez vous reconnecter."));
        } catch (SQLException e) {
            e.printStackTrace();
            throw new LostLinkException("Erreur interne du serveur.");
        }
    }
}
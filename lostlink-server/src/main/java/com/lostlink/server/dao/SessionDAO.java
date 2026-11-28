package com.lostlink.server.dao;

import com.lostlink.server.db.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public class SessionDAO {

    public void create(String token, long userId, int validHours) throws SQLException {
        String sql = "INSERT INTO sessions (token, user_id, expires_at) "
                + "VALUES (?, ?, DATE_ADD(NOW(), INTERVAL ? HOUR))";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, token);
            ps.setLong(2, userId);
            ps.setInt(3, validHours);
            ps.executeUpdate();
        }
    }

    /** Returns the user id only if the token exists AND has not expired. */
    public Optional<Long> findUserId(String token) throws SQLException {
        String sql = "SELECT user_id FROM sessions WHERE token = ? AND expires_at > NOW()";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, token);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getLong(1)) : Optional.empty();
            }
        }
    }

    public void delete(String token) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM sessions WHERE token = ?")) {
            ps.setString(1, token);
            ps.executeUpdate();
        }
    }

    public void deleteExpired() throws SQLException {
        try (Connection c = Database.getConnection();
             Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM sessions WHERE expires_at <= NOW()");
        }
    }
}
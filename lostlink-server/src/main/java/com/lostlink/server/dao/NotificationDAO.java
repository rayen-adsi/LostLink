package com.lostlink.server.dao;

import com.lostlink.common.dto.NotificationDTO;
import com.lostlink.common.enums.NotificationType;
import com.lostlink.server.db.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {

    /** True if this user already has this kind of notification for this match. */
    public boolean exists(long userId, long matchId, NotificationType type) throws SQLException {
        String sql = "SELECT 1 FROM notifications WHERE user_id = ? AND match_id = ? AND type = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, matchId);
            ps.setString(3, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public long insert(long userId, NotificationType type, String message, long matchId) throws SQLException {
        String sql = "INSERT INTO notifications (user_id, type, message, match_id) VALUES (?,?,?,?)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setString(2, type.name());
            ps.setString(3, message);
            ps.setLong(4, matchId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    public List<NotificationDTO> findByUser(long userId) throws SQLException {
        String sql = "SELECT id, type, message, match_id, is_read, created_at FROM notifications "
                + "WHERE user_id = ? ORDER BY created_at DESC, id DESC LIMIT 100";
        List<NotificationDTO> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long matchValue = rs.getLong("match_id");
                    Long matchId = rs.wasNull() ? null : matchValue;
                    list.add(new NotificationDTO(
                            rs.getLong("id"),
                            NotificationType.valueOf(rs.getString("type")),
                            rs.getString("message"),
                            matchId,
                            rs.getBoolean("is_read"),
                            rs.getTimestamp("created_at").toLocalDateTime()));
                }
            }
        }
        return list;
    }

    public int countUnread(long userId) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** The "AND user_id = ?" makes it impossible to touch somebody else's notification. */
    public void markRead(long id, long userId) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE notifications SET is_read = TRUE WHERE id = ? AND user_id = ?")) {
            ps.setLong(1, id);
            ps.setLong(2, userId);
            ps.executeUpdate();
        }
    }

    public void markAllRead(long userId) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND is_read = FALSE")) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        }
    }
}
package com.lostlink.chat.dao;

import com.lostlink.chat.db.ChatDatabase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ChatDAO {

    public record UserInfo(long id, String fullName) {}

    public record Participants(long lostOwnerId, long foundOwnerId) {
        public boolean includes(long userId) {
            return userId == lostOwnerId || userId == foundOwnerId;
        }
    }

    public record StoredMessage(long id, long matchId, long senderId, LocalDateTime sentAt, String content) {}

    /** The token must exist and must not be expired. */
    public Optional<UserInfo> findUserByToken(String token) throws SQLException {
        String sql = "SELECT u.id, u.full_name FROM sessions s JOIN users u ON u.id = s.user_id "
                + "WHERE s.token = ? AND s.expires_at > NOW()";
        try (Connection c = ChatDatabase.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, token);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                        ? Optional.of(new UserInfo(rs.getLong("id"), rs.getString("full_name")))
                        : Optional.empty();
            }
        }
    }

    /** The two people of a match: the owner of the LOST report and the owner of the FOUND report. */
    public Optional<Participants> findParticipants(long matchId) throws SQLException {
        String sql = "SELECT lr.user_id AS lost_owner, fr.user_id AS found_owner FROM matches m "
                + "JOIN reports lr ON lr.id = m.lost_report_id "
                + "JOIN reports fr ON fr.id = m.found_report_id WHERE m.id = ?";
        try (Connection c = ChatDatabase.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, matchId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                        ? Optional.of(new Participants(rs.getLong("lost_owner"), rs.getLong("found_owner")))
                        : Optional.empty();
            }
        }
    }

    public StoredMessage insertMessage(long matchId, long senderId, String content) throws SQLException {
        try (Connection c = ChatDatabase.getConnection()) {
            long id;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO messages (match_id, sender_id, content) VALUES (?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, matchId);
                ps.setLong(2, senderId);
                ps.setString(3, content);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    id = keys.getLong(1);
                }
            }
            try (PreparedStatement ps = c.prepareStatement("SELECT sent_at FROM messages WHERE id = ?")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return new StoredMessage(id, matchId, senderId,
                            rs.getTimestamp("sent_at").toLocalDateTime(), content);
                }
            }
        }
    }

    /** The last "limit" messages of a conversation, oldest first. */
    public List<StoredMessage> findHistory(long matchId, int limit) throws SQLException {
        String sql = "SELECT * FROM (SELECT id, match_id, sender_id, content, sent_at FROM messages "
                + "WHERE match_id = ? ORDER BY id DESC LIMIT ?) last_messages ORDER BY id ASC";
        List<StoredMessage> list = new ArrayList<>();
        try (Connection c = ChatDatabase.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, matchId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new StoredMessage(
                            rs.getLong("id"),
                            rs.getLong("match_id"),
                            rs.getLong("sender_id"),
                            rs.getTimestamp("sent_at").toLocalDateTime(),
                            rs.getString("content")));
                }
            }
        }
        return list;
    }
}
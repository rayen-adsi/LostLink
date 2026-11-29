package com.lostlink.server.dao;

import com.lostlink.common.enums.MatchLevel;
import com.lostlink.server.db.Database;
import com.lostlink.server.matching.MatchScore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MatchDAO {

    /** A match as stored in the database, plus the id of the owner of each report. */
    public record Row(long id, long lostReportId, long foundReportId, long lostOwnerId, long foundOwnerId,
                      double score, MatchLevel level, double scoreCategory, double scoreDescription,
                      double scoreLocation, double scoreDate, double scoreFeatures,
                      LocalDateTime createdAt) {}

    private static final String SELECT_ROW =
            "SELECT m.id, m.lost_report_id, m.found_report_id, lr.user_id AS lost_owner, "
                    + "fr.user_id AS found_owner, m.score, m.level, m.score_category, m.score_description, "
                    + "m.score_location, m.score_date, m.score_features, m.created_at "
                    + "FROM matches m "
                    + "JOIN reports lr ON lr.id = m.lost_report_id "
                    + "JOIN reports fr ON fr.id = m.found_report_id ";

    /** Returns the new match id, or empty if this pair already had a match. */
    public Optional<Long> insertIfAbsent(long lostReportId, long foundReportId, MatchScore s)
            throws SQLException {
        String sql = "INSERT IGNORE INTO matches (lost_report_id, found_report_id, score, score_category, "
                + "score_description, score_location, score_date, score_features, level) "
                + "VALUES (?,?,?,?,?,?,?,?,?)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, lostReportId);
            ps.setLong(2, foundReportId);
            ps.setDouble(3, s.total());
            ps.setDouble(4, s.category());
            ps.setDouble(5, s.description());
            ps.setDouble(6, s.location());
            ps.setDouble(7, s.date());
            ps.setDouble(8, s.features());
            ps.setString(9, s.level().name());

            if (ps.executeUpdate() == 0) {
                return Optional.empty(); // duplicate: nothing was inserted
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return Optional.of(keys.getLong(1));
            }
        }
    }

    public Optional<Row> findRowById(long id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_ROW + "WHERE m.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** All the matches where the user owns the LOST report or the FOUND report. */
    public List<Row> findRowsByUser(long userId) throws SQLException {
        String sql = SELECT_ROW + "WHERE lr.user_id = ? OR fr.user_id = ? "
                + "ORDER BY m.created_at DESC, m.id DESC";
        List<Row> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    private Row map(ResultSet rs) throws SQLException {
        return new Row(
                rs.getLong("id"),
                rs.getLong("lost_report_id"),
                rs.getLong("found_report_id"),
                rs.getLong("lost_owner"),
                rs.getLong("found_owner"),
                rs.getDouble("score"),
                MatchLevel.valueOf(rs.getString("level")),
                rs.getDouble("score_category"),
                rs.getDouble("score_description"),
                rs.getDouble("score_location"),
                rs.getDouble("score_date"),
                rs.getDouble("score_features"),
                rs.getTimestamp("created_at").toLocalDateTime());
    }
    /** All the matches of one LOST report (used when its owner closes it). */
    public List<Row> findRowsByLostReport(long lostReportId) throws SQLException {
        String sql = SELECT_ROW + "WHERE m.lost_report_id = ? ORDER BY m.id";
        List<Row> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, lostReportId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }
    /** All the matches of one FOUND report (used when this item is marked as returned). */
    public List<Row> findRowsByFoundReport(long foundReportId) throws SQLException {
        String sql = SELECT_ROW + "WHERE m.found_report_id = ? ORDER BY m.id";
        List<Row> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, foundReportId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }
}
package com.lostlink.server.dao;

import com.lostlink.server.db.Database;
import com.lostlink.server.matching.MatchScore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public class MatchDAO {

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
}
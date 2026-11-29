package com.lostlink.server.dao;

import com.lostlink.common.dto.ReportDTO;
import com.lostlink.common.dto.ReportRequest;
import com.lostlink.common.dto.ReportSearchCriteria;
import com.lostlink.common.enums.ReportStatus;
import com.lostlink.common.enums.ReportType;
import com.lostlink.server.db.Database;
import com.lostlink.server.model.ReportInfo;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ReportDAO {

    /** Minimal info used to check permissions without loading the whole report. */
    public record Meta(long ownerId, ReportType type, ReportStatus status) {}

    private static final String SELECT_BASE =
            "SELECT r.id, r.type, r.title, r.description, r.category_id, c.name AS category_name, "
                    + "r.color, r.brand, r.location_id, l.name AS location_name, r.event_date, r.status, "
                    + "r.user_id, u.full_name AS owner_name, r.private_details, "
                    + "(r.image_data IS NOT NULL) AS has_image, r.created_at "
                    + "FROM reports r "
                    + "JOIN categories c ON c.id = r.category_id "
                    + "JOIN locations l ON l.id = r.location_id "
                    + "JOIN users u ON u.id = r.user_id ";

    public long insert(long userId, ReportRequest req) throws SQLException {
        String sql = "INSERT INTO reports (user_id, type, title, description, category_id, color, brand, "
                + "location_id, event_date, private_details, image_data) VALUES (?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setString(2, req.type().name());
            ps.setString(3, req.title());
            ps.setString(4, req.description());
            ps.setInt(5, req.categoryId());
            ps.setString(6, req.color());
            ps.setString(7, req.brand());
            ps.setInt(8, req.locationId());
            ps.setDate(9, Date.valueOf(req.eventDate()));
            ps.setString(10, req.privateDetails());
            if (req.imageData() == null) {
                ps.setNull(11, Types.BLOB);
            } else {
                ps.setBytes(11, req.imageData());
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    /** The type (LOST/FOUND) is never changed. The image is replaced only if a new one is given. */
    public void update(long id, ReportRequest req) throws SQLException {
        boolean withImage = req.imageData() != null;
        String sql = "UPDATE reports SET title = ?, description = ?, category_id = ?, color = ?, brand = ?, "
                + "location_id = ?, event_date = ?, private_details = ?"
                + (withImage ? ", image_data = ?" : "")
                + " WHERE id = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, req.title());
            ps.setString(2, req.description());
            ps.setInt(3, req.categoryId());
            ps.setString(4, req.color());
            ps.setString(5, req.brand());
            ps.setInt(6, req.locationId());
            ps.setDate(7, Date.valueOf(req.eventDate()));
            ps.setString(8, req.privateDetails());
            int next = 9;
            if (withImage) {
                ps.setBytes(next++, req.imageData());
            }
            ps.setLong(next, id);
            ps.executeUpdate();
        }
    }

    public void updateStatus(long id, ReportStatus status) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE reports SET status = ? WHERE id = ?")) {
            ps.setString(1, status.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM reports WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    public Optional<Meta> findMeta(long id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT user_id, type, status FROM reports WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(new Meta(rs.getLong("user_id"),
                        ReportType.valueOf(rs.getString("type")),
                        ReportStatus.valueOf(rs.getString("status"))));
            }
        }
    }

    public Optional<ReportDTO> findById(long id, long viewerId) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BASE + "WHERE r.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs, viewerId)) : Optional.empty();
            }
        }
    }

    public Optional<byte[]> findImage(long id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT image_data FROM reports WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.ofNullable(rs.getBytes(1)) : Optional.empty();
            }
        }
    }

    public List<ReportDTO> findByUser(long userId) throws SQLException {
        String sql = SELECT_BASE + "WHERE r.user_id = ? ORDER BY r.created_at DESC, r.id DESC";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            return readAll(ps, userId);
        }
    }

    /** No status filter = ACTIVE and MATCHED reports (returned items are hidden). */
    public List<ReportDTO> search(ReportSearchCriteria cr, long viewerId) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_BASE).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();

        ReportStatus status = cr == null ? null : cr.status();
        if (status != null) {
            sql.append("AND r.status = ? ");
            params.add(status.name());
        } else {
            sql.append("AND r.status <> 'RETURNED' ");
        }

        if (cr != null) {
            if (cr.type() != null) {
                sql.append("AND r.type = ? ");
                params.add(cr.type().name());
            }
            if (cr.categoryId() != null) {
                sql.append("AND r.category_id = ? ");
                params.add(cr.categoryId());
            }
            if (cr.locationId() != null) {
                sql.append("AND r.location_id = ? ");
                params.add(cr.locationId());
            }
            if (cr.keyword() != null && !cr.keyword().isBlank()) {
                String kw = cr.keyword().trim();
                String pattern = "%" + kw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                sql.append("AND (r.title LIKE ? OR r.description LIKE ? OR r.brand LIKE ? "
                        + "OR r.color LIKE ? OR c.name LIKE ?) ");
                for (int i = 0; i < 5; i++) {
                    params.add(pattern);
                }
            }
        }
        sql.append("ORDER BY r.created_at DESC, r.id DESC LIMIT 200");

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            return readAll(ps, viewerId);
        }
    }

    private List<ReportDTO> readAll(PreparedStatement ps, long viewerId) throws SQLException {
        List<ReportDTO> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs, viewerId));
            }
        }
        return list;
    }

    private ReportDTO map(ResultSet rs, long viewerId) throws SQLException {
        long ownerId = rs.getLong("user_id");
        String privateDetails = ownerId == viewerId ? rs.getString("private_details") : null;
        return new ReportDTO(
                rs.getLong("id"),
                ReportType.valueOf(rs.getString("type")),
                rs.getString("title"),
                rs.getString("description"),
                rs.getInt("category_id"),
                rs.getString("category_name"),
                rs.getString("color"),
                rs.getString("brand"),
                rs.getInt("location_id"),
                rs.getString("location_name"),
                rs.getDate("event_date").toLocalDate(),
                ReportStatus.valueOf(rs.getString("status")),
                ownerId,
                rs.getString("owner_name"),
                privateDetails,
                rs.getBoolean("has_image"),
                rs.getTimestamp("created_at").toLocalDateTime());
    }
    // ===== Added for the matching engine (step 4B) =====

    private static final String SELECT_INFO =
            "SELECT r.id, r.user_id, r.type, r.status, r.title, r.description, r.category_id, "
                    + "r.color, r.brand, r.location_id, l.zone, r.event_date "
                    + "FROM reports r JOIN locations l ON l.id = r.location_id ";

    public Optional<ReportInfo> findInfo(long id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_INFO + "WHERE r.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapInfo(rs)) : Optional.empty();
            }
        }
    }

    /** Reports of the OPPOSITE type, not returned yet, posted by other users. */
    public List<ReportInfo> findCandidates(ReportInfo base) throws SQLException {
        ReportType opposite = base.type() == ReportType.LOST ? ReportType.FOUND : ReportType.LOST;
        String sql = SELECT_INFO + "WHERE r.type = ? AND r.status <> 'RETURNED' AND r.user_id <> ? "
                + "ORDER BY r.created_at DESC LIMIT 500";
        List<ReportInfo> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, opposite.name());
            ps.setLong(2, base.userId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapInfo(rs));
                }
            }
        }
        return list;
    }

    /** ACTIVE becomes MATCHED. A report that is already MATCHED or RETURNED does not change. */
    public void markMatched(long id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE reports SET status = 'MATCHED' WHERE id = ? AND status = 'ACTIVE'")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    private ReportInfo mapInfo(ResultSet rs) throws SQLException {
        return new ReportInfo(
                rs.getLong("id"),
                rs.getLong("user_id"),
                ReportType.valueOf(rs.getString("type")),
                ReportStatus.valueOf(rs.getString("status")),
                rs.getString("title"),
                rs.getString("description"),
                rs.getInt("category_id"),
                rs.getString("color"),
                rs.getString("brand"),
                rs.getInt("location_id"),
                rs.getString("zone"),
                rs.getDate("event_date").toLocalDate());
    }
}
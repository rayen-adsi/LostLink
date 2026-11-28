package com.lostlink.server.dao;

import com.lostlink.common.enums.UserType;
import com.lostlink.server.db.Database;
import com.lostlink.server.model.UserRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public class UserDAO {

    public long insert(String fullName, String email, String passwordHash,
                       String phone, UserType userType) throws SQLException {
        String sql = "INSERT INTO users (full_name, email, password_hash, phone, user_type) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, passwordHash);
            ps.setString(4, phone);
            ps.setString(5, userType.name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    public Optional<UserRecord> findByEmail(String email) throws SQLException {
        return findOne("SELECT * FROM users WHERE email = ?", email);
    }

    public Optional<UserRecord> findById(long id) throws SQLException {
        return findOne("SELECT * FROM users WHERE id = ?", id);
    }

    public void updateProfile(long id, String fullName, String phone) throws SQLException {
        String sql = "UPDATE users SET full_name = ?, phone = ? WHERE id = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, phone);
            ps.setLong(3, id);
            ps.executeUpdate();
        }
    }

    private Optional<UserRecord> findOne(String sql, Object param) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    private UserRecord map(ResultSet rs) throws SQLException {
        return new UserRecord(
                rs.getLong("id"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getString("phone"),
                UserType.valueOf(rs.getString("user_type")),
                rs.getTimestamp("created_at").toLocalDateTime());
    }
}
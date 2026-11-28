package com.lostlink.server.dao;

import com.lostlink.common.dto.CategoryDTO;
import com.lostlink.common.dto.LocationDTO;
import com.lostlink.server.db.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ReferenceDAO {

    public List<CategoryDTO> findCategories() throws SQLException {
        List<CategoryDTO> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, name FROM categories ORDER BY id")) {
            while (rs.next()) {
                list.add(new CategoryDTO(rs.getInt("id"), rs.getString("name")));
            }
        }
        return list;
    }

    public List<LocationDTO> findLocations() throws SQLException {
        List<LocationDTO> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, name, zone FROM locations ORDER BY id")) {
            while (rs.next()) {
                list.add(new LocationDTO(rs.getInt("id"), rs.getString("name"), rs.getString("zone")));
            }
        }
        return list;
    }

    public boolean categoryExists(int id) throws SQLException {
        return exists("SELECT 1 FROM categories WHERE id = ?", id);
    }

    public boolean locationExists(int id) throws SQLException {
        return exists("SELECT 1 FROM locations WHERE id = ?", id);
    }

    private boolean exists(String sql, int id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
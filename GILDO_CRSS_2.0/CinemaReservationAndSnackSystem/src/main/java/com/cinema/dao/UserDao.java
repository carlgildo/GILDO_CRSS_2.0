package com.cinema.dao;

import com.cinema.model.User;
import java.sql.*;
import java.util.*;

public class UserDao {
    private static final Set<String> STAFF_ROLES = Set.of("MANAGER", "CASHIER");

    /** Public registration is CUSTOMER-only. */
    public boolean register(String username, String passwordHash) throws SQLException {
        return insertUser(username, passwordHash, "CUSTOMER", "PENDING");
    }

    /** Admin-created staff accounts are approved immediately. */
    public boolean createStaffAccount(String username, String passwordHash, String role) throws SQLException {
        if (!STAFF_ROLES.contains(role)) throw new IllegalArgumentException("Staff role must be MANAGER or CASHIER.");
        return insertUser(username, passwordHash, role, "APPROVED");
    }

    private boolean insertUser(String username, String passwordHash, String role, String status) throws SQLException {
        String sql = "INSERT INTO users(username,password_hash,role,status) VALUES(?,?,?,?)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username); ps.setString(2, passwordHash); ps.setString(3, role); ps.setString(4, status);
            ps.executeUpdate(); return true;
        } catch (SQLException e) {
            if (e.getErrorCode() == 19 || (e.getMessage() != null && e.getMessage().toLowerCase().contains("unique"))) return false;
            throw e;
        }
    }

    public Optional<User> findByUsername(String username) throws SQLException {
        String sql = "SELECT id,username,password_hash,role,status FROM users WHERE username=?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? Optional.of(map(rs)) : Optional.empty(); }
        }
    }

    public List<User> getAllUsers() throws SQLException { return query("SELECT id,username,password_hash,role,status FROM users ORDER BY id"); }
    public List<User> getPendingUsers() throws SQLException { return query("SELECT id,username,password_hash,role,status FROM users WHERE status='PENDING' ORDER BY id"); }

    public boolean approveUser(int userId) throws SQLException {
        String sql = "UPDATE users SET status = 'APPROVED' WHERE id = ?;";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId); return ps.executeUpdate() == 1;
        }
    }

    private List<User> query(String sql) throws SQLException {
        List<User> list = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    private User map(ResultSet rs) throws SQLException {
        return new User(rs.getInt("id"), rs.getString("username"), rs.getString("password_hash"), rs.getString("role"), rs.getString("status"));
    }
}

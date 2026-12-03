package com.cinema.dao;

import com.cinema.model.ActivityLog;
import java.sql.*;
import java.util.*;

public class ActivityLogDao {
    public void logAction(int userId, String actionType, String description) throws SQLException {
        String sql = "INSERT INTO activity_logs(user_id,action_type,description) VALUES(?,?,?)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId); ps.setString(2, actionType); ps.setString(3, description); ps.executeUpdate();
        }
    }
    public List<ActivityLog> getAllLogs() throws SQLException { return query("SELECT * FROM activity_logs ORDER BY timestamp DESC,id DESC", null); }
    public List<ActivityLog> getLogsByUserId(int userId) throws SQLException { return query("SELECT * FROM activity_logs WHERE user_id=? ORDER BY timestamp DESC,id DESC", userId); }
    public int clearAllLogs() throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM activity_logs")) { return ps.executeUpdate(); }
    }
    private List<ActivityLog> query(String sql, Integer userId) throws SQLException {
        List<ActivityLog> logs = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (userId != null) ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) logs.add(new ActivityLog(rs.getInt("id"), rs.getInt("user_id"), rs.getString("action_type"), rs.getString("description"), rs.getString("timestamp")));
            }
        }
        return logs;
    }
}

package com.cinema.dao;

import com.cinema.security.PasswordHasher;
import java.sql.*;

/** Creates/upgrades the users table, audit table, and default administrator. */
public final class DatabaseInitializer {
    private static final String ADMIN_USERNAME = "admincrss";
    private static final String ADMIN_PASSWORD = "admincrss";
    private static final String[] ROLES = {"ADMIN", "MANAGER", "CASHIER", "CUSTOMER"};

    private DatabaseInitializer() { }

    public static void initialize() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (!tableExists(connection, "users")) {
                createUsersTable(connection, "users");
            } else if (requiresMigration(connection)) {
                migrateUsersTable(connection);
            }
            createActivityLogsTable(connection);
            createProductsTable(connection);
            ensureDefaultAdmin(connection);
        }
    }

    private static boolean tableExists(Connection c, String table) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM sqlite_master WHERE type='table' AND name=?")) {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    private static boolean requiresMigration(Connection c) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT sql FROM sqlite_master WHERE type='table' AND name='users'")) {
            if (!rs.next() || rs.getString(1) == null) return true;
            String sql = rs.getString(1).toUpperCase();
            for (String role : ROLES) if (!sql.contains("'" + role + "'")) return true;
            return !sql.contains("'APPROVED'") || !sql.contains("'PENDING'") || !sql.contains("'REJECTED'");
        }
    }

    private static void createUsersTable(Connection c, String name) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS " + name + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "username TEXT NOT NULL COLLATE NOCASE UNIQUE,"
                + "password_hash TEXT NOT NULL,"
                + "role TEXT NOT NULL CHECK (role IN ('ADMIN','MANAGER','CASHIER','CUSTOMER')) ,"
                + "status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','APPROVED','REJECTED')) ,"
                + "created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)";
        try (Statement st = c.createStatement()) { st.execute(sql); }
    }

    /** Converts legacy TEACHER/STUDENT accounts to CUSTOMER and ACTIVE to APPROVED. */
    private static void migrateUsersTable(Connection c) throws SQLException {
        try (Statement st = c.createStatement()) { st.execute("PRAGMA foreign_keys = OFF"); }
        boolean committed = false;
        try {
            c.setAutoCommit(false);
            try (Statement st = c.createStatement()) { st.execute("DROP TABLE IF EXISTS users_new"); }
            createUsersTable(c, "users_new");
            String copy = "INSERT INTO users_new (id,username,password_hash,role,status,created_at) "
                    + "SELECT id,username,password_hash, "
                    + "CASE WHEN role='ADMIN' THEN 'ADMIN' "
                    + "WHEN role='MANAGER' THEN 'MANAGER' WHEN role='CASHIER' THEN 'CASHIER' ELSE 'CUSTOMER' END, "
                    + "CASE WHEN status='ACTIVE' THEN 'APPROVED' "
                    + "WHEN status IN ('PENDING','APPROVED','REJECTED') THEN status ELSE 'PENDING' END, "
                    + "created_at FROM users";
            try (Statement st = c.createStatement()) {
                st.executeUpdate(copy);
                st.execute("DROP TABLE users");
                st.execute("ALTER TABLE users_new RENAME TO users");
            }
            c.commit();
            committed = true;
        } finally {
            if (!committed) try { c.rollback(); } catch (SQLException ignored) { }
            c.setAutoCommit(true);
            try (Statement st = c.createStatement()) { st.execute("PRAGMA foreign_keys = ON"); }
        }
    }

    private static void createActivityLogsTable(Connection c) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS activity_logs ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "user_id INTEGER NOT NULL, action_type TEXT NOT NULL, description TEXT NOT NULL,"
                + "timestamp TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                + "FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE)";
        try (Statement st = c.createStatement()) { st.execute(sql); }
    }

    private static void createProductsTable(Connection c) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS products ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL COLLATE NOCASE UNIQUE,"
                + "category TEXT NOT NULL,"
                + "price REAL NOT NULL CHECK(price >= 0),"
                + "stock INTEGER NOT NULL DEFAULT 0 CHECK(stock >= 0),"
                + "description TEXT NOT NULL DEFAULT '',"
                + "created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                + "updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)";
        try (Statement st = c.createStatement()) { st.execute(sql); }
    }

    private static void ensureDefaultAdmin(Connection c) throws SQLException {
        String hash;
        try { hash = PasswordHasher.hashPassword(ADMIN_PASSWORD); }
        catch (Exception e) { throw new SQLException("Could not hash default administrator password.", e); }

        // Upgrade the previous built-in account name without creating a duplicate.
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE users SET username=?, password_hash=?, role='ADMIN', status='APPROVED' WHERE username='cinema_admin' AND NOT EXISTS (SELECT 1 FROM users WHERE username=?)")) {
            ps.setString(1, ADMIN_USERNAME);
            ps.setString(2, hash);
            ps.setString(3, ADMIN_USERNAME);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT OR IGNORE INTO users(username,password_hash,role,status) VALUES(?,?,'ADMIN','APPROVED')")) {
            ps.setString(1, ADMIN_USERNAME);
            ps.setString(2, hash);
            ps.executeUpdate();
        }
        // Keep the requested demo credentials usable on every startup.
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE users SET password_hash=?, role='ADMIN', status='APPROVED' WHERE username=?")) {
            ps.setString(1, hash);
            ps.setString(2, ADMIN_USERNAME);
            ps.executeUpdate();
        }
    }
}

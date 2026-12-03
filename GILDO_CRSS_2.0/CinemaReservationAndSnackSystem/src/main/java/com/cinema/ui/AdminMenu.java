package com.cinema.ui;

import com.cinema.dao.*;
import com.cinema.model.*;
import com.cinema.security.PasswordHasher;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

public class AdminMenu {
    private final Scanner scanner;
    private final User currentAdmin;
    private final UserDao userDao;
    private final ActivityLogDao logDao;

    public AdminMenu(Scanner scanner, User currentAdmin, UserDao userDao, ActivityLogDao logDao) {
        this.scanner = scanner; this.currentAdmin = currentAdmin; this.userDao = userDao; this.logDao = logDao;
    }

    public void run() {
        boolean running = true;
        while (running) {
            System.out.println("\n========== ADMIN MENU ==========");
            System.out.println("1. View All System Users");
            System.out.println("2. View Pending Customer Registrations");
            System.out.println("3. Approve Customer Account");
            System.out.println("4. Create Manager / Cashier Account");
            System.out.println("5. View Activity Logs");
            System.out.println("6. Logout");
            System.out.print("Enter your choice: ");
            switch (scanner.nextLine().trim()) {
                case "1" -> displayUsers(false);
                case "2" -> displayUsers(true);
                case "3" -> approvePendingUser();
                case "4" -> createStaffAccount();
                case "5" -> auditMenu();
                case "6" -> running = false;
                default -> System.out.println("Invalid choice. Enter 1 to 6.");
            }
        }
        System.out.println("Administrator logout successful.");
    }

    private void displayUsers(boolean pendingOnly) {
        try {
            List<User> users = pendingOnly ? userDao.getPendingUsers() : userDao.getAllUsers();
            System.out.println(pendingOnly ? "\n========== PENDING REGISTRATIONS ==========" : "\n========== ALL SYSTEM USERS ==========");
            printUsers(users);
        } catch (SQLException e) { System.out.println("Could not retrieve users: " + e.getMessage()); }
    }

    private void approvePendingUser() {
        try {
            List<User> pending = userDao.getPendingUsers();
            if (pending.isEmpty()) { System.out.println("There are no pending registrations."); return; }
            printUsers(pending);
            System.out.print("Enter pending User ID to approve (0 to cancel): ");
            String raw = scanner.nextLine().trim();
            if ("0".equals(raw)) return;
            int id;
            try { id = Integer.parseInt(raw); } catch (NumberFormatException e) { System.out.println("Enter a numeric User ID."); return; }
            boolean isPending = pending.stream().anyMatch(u -> u.id() == id);
            if (!isPending) { System.out.println("That ID is not in the pending list."); return; }
            if (userDao.approveUser(id)) {
                safeLog("USER_APPROVED", "Admin " + currentAdmin.id() + " approved user " + id);
                System.out.println("User account " + id + " approved.");
            } else System.out.println("Approval was not completed.");
        } catch (SQLException e) { System.out.println("Could not approve user: " + e.getMessage()); }
    }

    private void createStaffAccount() {
        System.out.println("\n========== CREATE STAFF ACCOUNT ==========");
        System.out.print("Enter username (4-50 characters): ");
        String username = scanner.nextLine().trim();
        if (!validUsername(username)) { System.out.println("Invalid username format or length."); return; }
        System.out.print("Enter password (8-128 characters): ");
        String password = scanner.nextLine();
        if (password.length() < 8 || password.length() > 128) { System.out.println("Password must be 8-128 characters."); return; }
        System.out.println("1. MANAGER\n2. CASHIER");
        System.out.print("Select staff role: ");
        String role = switch (scanner.nextLine().trim()) { case "1" -> "MANAGER"; case "2" -> "CASHIER"; default -> null; };
        if (role == null) { System.out.println("Invalid role."); return; }
        try {
            String hash = PasswordHasher.hashPassword(password);
            if (userDao.createStaffAccount(username, hash, role)) {
                safeLog("STAFF_ACCOUNT_CREATED", "Admin " + currentAdmin.id() + " created " + role + " account " + username);
                System.out.println(role + " account created and APPROVED.");
            } else System.out.println("Username already exists.");
        } catch (Exception e) { System.out.println("Could not create staff account: " + e.getMessage()); }
    }

    private void auditMenu() {
        boolean open = true;
        while (open) {
            System.out.println("\n========== ACTIVITY LOGS ==========");
            System.out.println("1. View All Logs\n2. Filter Logs by User ID\n3. Clear All Logs\n4. Return");
            System.out.print("Enter choice: ");
            switch (scanner.nextLine().trim()) {
                case "1" -> showLogs(null);
                case "2" -> {
                    System.out.print("Enter numeric User ID: ");
                    try { showLogs(Integer.parseInt(scanner.nextLine().trim())); }
                    catch (NumberFormatException e) { System.out.println("User ID must be numeric."); }
                }
                case "3" -> {
                    System.out.print("Are you sure you want to clear all logs? (Y/N): ");
                    if ("Y".equalsIgnoreCase(scanner.nextLine().trim())) {
                        try { int count = logDao.clearAllLogs(); System.out.println(count + " log(s) deleted."); }
                        catch (SQLException e) { System.out.println("Could not clear logs: " + e.getMessage()); }
                    } else System.out.println("Clear action cancelled.");
                }
                case "4" -> open = false;
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void showLogs(Integer userId) {
        try {
            List<ActivityLog> logs = userId == null ? logDao.getAllLogs() : logDao.getLogsByUserId(userId);
            System.out.printf("%-5s | %-8s | %-22s | %-45s | %-20s%n", "ID", "USER ID", "ACTION TYPE", "DESCRIPTION", "TIMESTAMP");
            for (ActivityLog l : logs) System.out.printf("%-5d | %-8d | %-22s | %-45s | %-20s%n", l.id(), l.userId(), fit(l.actionType(),22), fit(l.description(),45), l.timestamp());
            if (logs.isEmpty()) System.out.println("No activity logs found.");
        } catch (SQLException e) { System.out.println("Could not retrieve logs: " + e.getMessage()); }
    }

    private void printUsers(List<User> users) {
        System.out.printf("%-6s | %-22s | %-10s | %-10s%n", "ID", "USERNAME", "ROLE", "STATUS");
        for (User u : users) System.out.printf("%-6d | %-22s | %-10s | %-10s%n", u.id(), fit(u.username(),22), u.role(), u.status());
        if (users.isEmpty()) System.out.println("No users found.");
    }
    private void safeLog(String type, String desc) {
        try { logDao.logAction(currentAdmin.id(), type, desc); }
        catch (SQLException e) { System.out.println("Warning: operation succeeded but audit log failed: " + e.getMessage()); }
    }
    private boolean validUsername(String s) { return s.length() >= 4 && s.length() <= 50 && s.matches("[A-Za-z0-9_.-]+"); }
    private String fit(String s, int n) { return s.length() <= n ? s : s.substring(0,n-1) + "…"; }
}

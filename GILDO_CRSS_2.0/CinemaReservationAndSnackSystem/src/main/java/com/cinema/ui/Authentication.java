package com.cinema.ui;

import com.cinema.dao.*;
import com.cinema.model.User;
import com.cinema.security.PasswordHasher;
import java.sql.SQLException;
import java.util.Optional;
import java.util.Scanner;

public class Authentication {
    private final Scanner scanner; private final UserDao userDao; private final ActivityLogDao logDao;
    public Authentication(Scanner scanner, UserDao userDao, ActivityLogDao logDao) { this.scanner=scanner; this.userDao=userDao; this.logDao=logDao; }

    public void login() {
        System.out.println("\n========== LOGIN ==========");
        System.out.print("Enter username: "); String username=scanner.nextLine().trim();
        System.out.print("Enter password: "); String password=scanner.nextLine();
        if (username.isEmpty() || password.isEmpty()) { System.out.println("Username and password are required."); return; }
        try {
            Optional<User> found=userDao.findByUsername(username);
            if (found.isEmpty() || !PasswordHasher.verifyPassword(password, found.get().passwordHash())) { System.out.println("Invalid username or password."); return; }
            User user=found.get();
            if (!"APPROVED".equals(user.status())) {
                System.out.println("Login denied: account status is " + user.status() + ". Please contact the administrator if needed."); return;
            }
            System.out.println("Login successful. Welcome, " + user.username() + " (" + user.role() + ").");
            safeLog(user.id(), "USER_LOGIN", "User " + user.username() + " logged in.");
            route(user);
            safeLog(user.id(), "USER_LOGOUT", "User " + user.username() + " logged out.");
        } catch (SQLException e) { System.out.println("Database error during login: " + e.getMessage()); }
        catch (Exception e) { System.out.println("Authentication error: " + e.getMessage()); }
    }

    private void route(User user) {
        switch (user.role()) {
            case "ADMIN" -> new AdminMenu(scanner, user, userDao, logDao).run();
            case "MANAGER", "CASHIER", "CUSTOMER" -> new RoleDashboard(scanner, new ProductDao(), logDao).run(user);
            default -> System.out.println("Access denied: unsupported account role.");
        }
    }
    private void safeLog(int id, String type, String description) {
        try { logDao.logAction(id,type,description); }
        catch (SQLException e) { System.out.println("Warning: activity could not be recorded: " + e.getMessage()); }
    }
}

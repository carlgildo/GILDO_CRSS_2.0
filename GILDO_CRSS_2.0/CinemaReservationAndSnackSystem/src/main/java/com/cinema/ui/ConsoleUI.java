package com.cinema.ui;

import com.cinema.dao.*;
import com.cinema.security.PasswordHasher;
import java.sql.SQLException;
import java.util.Scanner;

public class ConsoleUI {
    private final Scanner scanner; private final UserDao userDao; private final Authentication authentication;
    public ConsoleUI(Scanner scanner, UserDao userDao, ActivityLogDao logDao) {
        this.scanner=scanner; this.userDao=userDao; this.authentication=new Authentication(scanner,userDao,logDao);
    }
    public void run() {
        boolean running=true;
        while(running) {
            System.out.println("\n==============================================\n       CINEMA RESERVATION AND SNACK SYSTEM\n==============================================");
            System.out.println("1. Register Customer Account\n2. Login\n3. Exit");
            System.out.print("Enter your choice: ");
            switch(scanner.nextLine().trim()) {
                case "1" -> registerCustomer();
                case "2" -> authentication.login();
                case "3" -> { running=false; System.out.println("Application exited safely. Goodbye!"); }
                default -> System.out.println("Invalid choice. Enter 1, 2, or 3.");
            }
        }
    }
    private void registerCustomer() {
        System.out.println("\n========== CUSTOMER REGISTRATION ==========");
        System.out.print("Enter username (4-50 characters): "); String username=scanner.nextLine().trim();
        if(username.length()<4 || username.length()>50 || !username.matches("[A-Za-z0-9_.-]+")) { System.out.println("Invalid username. Use 4-50 letters, numbers, dots, underscores, or hyphens."); return; }
        System.out.print("Enter password (8-128 characters): "); String password=scanner.nextLine();
        if(password.length()<8 || password.length()>128) { System.out.println("Password must be 8-128 characters."); return; }
        try {
            String hash=PasswordHasher.hashPassword(password);
            if(userDao.register(username,hash)) System.out.println("Registration successful. Role: CUSTOMER | Status: PENDING. Wait for admin approval.");
            else System.out.println("Registration failed: username already exists.");
        } catch(SQLException e) { System.out.println("Registration database error: " + e.getMessage()); }
        catch(Exception e) { System.out.println("Registration failed: " + e.getMessage()); }
    }
}

package com.cinema;

import com.cinema.dao.*;
import com.cinema.ui.ConsoleUI;
import java.sql.SQLException;
import java.util.Scanner;

/** Single application entry point. */
public final class Main {
    private Main() { }
    public static void main(String[] args) {
        try {
            DatabaseInitializer.initialize();
            UserDao userDao=new UserDao();
            ActivityLogDao logDao=new ActivityLogDao();
            try(Scanner scanner=new Scanner(System.in)) { new ConsoleUI(scanner,userDao,logDao).run(); }
        } catch(SQLException e) { System.err.println("Application could not start because of a database error: " + e.getMessage()); }
    }
}

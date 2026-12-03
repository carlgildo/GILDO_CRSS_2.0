# Cinema Reservation and Snack System

## Requirements
- JDK 17 or newer
- Apache Maven 3.9 or newer

## Run
From the project root (the folder containing `pom.xml`):

```bash
mvn clean compile
mvn exec:java
```

The SQLite database `CinemaReservationAndSnackSystem.db` is created in the project root.

## Default administrator (school-project/demo account)
- Username: `admincrss`
- Password: `admincrss`
- Role: `ADMIN`
- Status: `APPROVED`

The initializer creates this account if needed and updates the old built-in `cinema_admin` account to the new username when possible. It also ensures the requested demo password works on startup. This simple password is not suitable for a real production system.

## Roles
- **ADMIN** — views all users, views pending customer registrations, approves customers, creates manager/cashier accounts, and views/filters/clears activity logs.
- **MANAGER** — has a role-specific dashboard intended for movie/showtime management, snack inventory, and reports.
- **CASHIER** — has one dashboard for both movie reservation/ticket transactions and snack orders/payments. Reservation and snacks do not require separate cashier roles.
- **CUSTOMER** — can register publicly. New customer accounts start as `PENDING` and must be approved by the administrator before login.

Only CUSTOMER registration is public. MANAGER and CASHIER accounts are created by ADMIN from the Admin Menu and are approved immediately. ADMIN is seeded by database initialization.

## Important scope note
The supplied project source did not contain movie, showtime, reservation, ticket-payment, snack-order, or inventory DAO/model/database modules. The MANAGER, CASHIER, and CUSTOMER dashboards therefore provide the role navigation and clearly identify those business options as planned/not yet connected. They do not pretend to process real reservations or snack orders. Those modules must be implemented and connected before those operations can be used or shown as completed in the system flowchart.

## Database migration
At startup, the initializer upgrades the older users table. Existing `TEACHER` and `STUDENT` accounts are converted to `CUSTOMER`; old `ACTIVE` statuses become `APPROVED`. User IDs, usernames, password hashes, and creation timestamps are preserved. The new roles are `ADMIN`, `MANAGER`, `CASHIER`, and `CUSTOMER`.

The `activity_logs` table is created during initialization. Login/logout, customer approval, and staff-account creation are recorded. The admin can view all logs, filter by User ID, or clear logs after confirmation. Reservation/snack-order audit events will need to be added when those business DAOs are implemented.

## Project structure

```text
CinemaReservationAndSnackSystem/
├── pom.xml
└── src/main/java/com/cinema/
    ├── Main.java
    ├── dao/
    │   ├── ActivityLogDao.java
    │   ├── DatabaseConnection.java
    │   ├── DatabaseInitializer.java
    │   └── UserDao.java
    ├── model/
    │   ├── ActivityLog.java
    │   └── User.java
    ├── security/
    │   └── PasswordHasher.java
    └── ui/
        ├── AdminMenu.java
        ├── Authentication.java
        ├── ConsoleUI.java
        └── RoleDashboard.java
```

## Product management (MANAGER)
The MANAGER dashboard now includes Add Product, View Products, Update Product, and Delete Product. Product records are stored in the SQLite `products` table, with prepared statements, non-negative price/stock validation, and confirmation before deletion. Add/update/delete actions are written to `activity_logs` for the logged-in manager. The `products` table is created automatically by `DatabaseInitializer` on startup.

Note: movie reservation, ticketing, snack checkout/payment, and reporting workflows remain placeholders because those modules were not present in the supplied starter project.

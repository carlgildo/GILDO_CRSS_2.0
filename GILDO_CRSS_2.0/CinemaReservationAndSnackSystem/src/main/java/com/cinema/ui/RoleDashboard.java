package com.cinema.ui;

import com.cinema.dao.ActivityLogDao;
import com.cinema.dao.ProductDao;
import com.cinema.model.Product;
import com.cinema.model.User;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/** Role dashboards. Product CRUD is available to MANAGER; cashier/customer menus remain navigation placeholders. */
public class RoleDashboard {
    private final Scanner scanner; private final ProductDao productDao; private final ActivityLogDao logDao;
    public RoleDashboard(Scanner scanner, ProductDao productDao, ActivityLogDao logDao) { this.scanner=scanner; this.productDao=productDao; this.logDao=logDao; }

    public void run(User user) {
        boolean active=true;
        while(active){
            System.out.println("\n========== "+user.role()+" DASHBOARD ==========");
            System.out.println("Logged in as: "+user.username());
            switch(user.role()){
                case "MANAGER" -> { System.out.println("1. Add Product"); System.out.println("2. View Products"); System.out.println("3. Update Product"); System.out.println("4. Delete Product"); System.out.println("5. Movie and Showtime Management (planned)"); System.out.println("6. View Sales/Operations Reports (planned)"); }
                case "CASHIER" -> { System.out.println("1. Process Movie Reservation / Ticket Transaction (planned)"); System.out.println("2. Process Snack Order / Payment (planned)"); }
                case "CUSTOMER" -> { System.out.println("1. Browse Movies and Showtimes (planned)"); System.out.println("2. Make a Movie Reservation (planned)"); System.out.println("3. View / Order Snacks (planned)"); }
                default -> { System.out.println("Unsupported role."); return; }
            }
            System.out.println("0. Logout"); System.out.print("Enter your choice: "); String choice=scanner.nextLine().trim();
            if("0".equals(choice)){active=false; System.out.println("Logout successful. Returning to the main menu..."); continue;}
            if("MANAGER".equals(user.role())) {
                try { switch(choice){
                    case "1" -> addProduct(user); case "2" -> viewProducts(); case "3" -> updateProduct(user); case "4" -> deleteProduct(user);
                    case "5", "6" -> System.out.println("This module is not implemented in the supplied project yet.");
                    default -> System.out.println("Invalid menu choice.");
                }} catch(SQLException e){System.out.println("Product database operation failed: "+e.getMessage());}
            } else System.out.println("This workflow is not implemented in the supplied project yet.");
        }
    }
    private void addProduct(User user) throws SQLException {
        System.out.println("\n--- ADD PRODUCT ---"); String name=readRequired("Product name: "); String category=readRequired("Category (e.g. Snack/Drink): ");
        double price=readNonNegativeDouble("Price: "); int stock=readNonNegativeInt("Stock quantity: "); System.out.print("Description (optional): "); String description=scanner.nextLine().trim();
        int id=productDao.addProduct(name,category,price,stock,description); System.out.println("Product added successfully. Product ID: "+id); log(user,"PRODUCT_ADDED","Added product: "+name+" (ID "+id+")");
    }
    private void viewProducts() throws SQLException {
        List<Product> products=productDao.getAllProducts(); System.out.println("\n--- PRODUCT LIST ---");
        if(products.isEmpty()){System.out.println("No products found.");return;}
        System.out.printf("%-5s %-22s %-14s %10s %8s %s%n","ID","NAME","CATEGORY","PRICE","STOCK","DESCRIPTION");
        for(Product p:products) System.out.printf("%-5d %-22s %-14s %10.2f %8d %s%n",p.id(),p.name(),p.category(),p.price(),p.stock(),p.description());
    }
    private void updateProduct(User user) throws SQLException {
        System.out.println("\n--- UPDATE PRODUCT ---"); int id=readPositiveInt("Product ID to update: ");
        var existing=productDao.findById(id); if(existing.isEmpty()){System.out.println("Product not found.");return;} Product old=existing.get();
        System.out.println("Press ENTER to keep the current value."); String name=readOptional("Name ["+old.name()+"]: ",old.name()); String category=readOptional("Category ["+old.category()+"]: ",old.category());
        double price=readOptionalDouble("Price ["+old.price()+"]: ",old.price()); int stock=readOptionalInt("Stock ["+old.stock()+"]: ",old.stock()); String description=readOptional("Description ["+old.description()+"]: ",old.description());
        if(productDao.updateProduct(id,name,category,price,stock,description)){System.out.println("Product updated successfully.");log(user,"PRODUCT_UPDATED","Updated product ID "+id+": "+name);}else System.out.println("Product was not updated.");
    }
    private void deleteProduct(User user) throws SQLException {
        System.out.println("\n--- DELETE PRODUCT ---"); int id=readPositiveInt("Product ID to delete: "); var found=productDao.findById(id);
        if(found.isEmpty()){System.out.println("Product not found.");return;} System.out.print("Delete '"+found.get().name()+"'? Type YES to confirm: ");
        if("YES".equalsIgnoreCase(scanner.nextLine().trim()) && productDao.deleteProduct(id)){System.out.println("Product deleted successfully.");log(user,"PRODUCT_DELETED","Deleted product ID "+id+": "+found.get().name());}else System.out.println("Delete cancelled or product not found.");
    }
    private void log(User u,String type,String description){try{logDao.logAction(u.id(),type,description);}catch(SQLException e){System.out.println("Warning: action could not be logged: "+e.getMessage());}}
    private String readRequired(String prompt){while(true){System.out.print(prompt);String v=scanner.nextLine().trim();if(!v.isEmpty())return v;System.out.println("This field is required.");}}
    private int readPositiveInt(String prompt){while(true){int v=readNonNegativeInt(prompt);if(v>0)return v;System.out.println("Enter a number greater than zero.");}}
    private int readNonNegativeInt(String prompt){while(true){System.out.print(prompt);try{int v=Integer.parseInt(scanner.nextLine().trim());if(v>=0)return v;}catch(NumberFormatException ignored){}System.out.println("Enter a valid whole number (0 or greater).");}}
    private double readNonNegativeDouble(String prompt){while(true){System.out.print(prompt);try{double v=Double.parseDouble(scanner.nextLine().trim());if(Double.isFinite(v)&&v>=0)return v;}catch(NumberFormatException ignored){}System.out.println("Enter a valid amount (0 or greater).");}}
    private String readOptional(String prompt,String old){System.out.print(prompt);String v=scanner.nextLine().trim();return v.isEmpty()?old:v;}
    private int readOptionalInt(String prompt,int old){while(true){System.out.print(prompt);String s=scanner.nextLine().trim();if(s.isEmpty())return old;try{int v=Integer.parseInt(s);if(v>=0)return v;}catch(NumberFormatException ignored){}System.out.println("Enter a whole number (0 or greater), or press ENTER to keep current.");}}
    private double readOptionalDouble(String prompt,double old){while(true){System.out.print(prompt);String s=scanner.nextLine().trim();if(s.isEmpty())return old;try{double v=Double.parseDouble(s);if(Double.isFinite(v)&&v>=0)return v;}catch(NumberFormatException ignored){}System.out.println("Enter a valid amount (0 or greater), or press ENTER to keep current.");}}
}

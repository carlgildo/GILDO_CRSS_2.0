package com.cinema.dao;

import com.cinema.model.Product;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** SQLite data-access operations for cinema products and snacks. */
public class ProductDao {
    public int addProduct(String name, String category, double price, int stock, String description) throws SQLException {
        String sql = "INSERT INTO products(name,category,price,stock,description) VALUES(?,?,?,?,?)";
        try (Connection c=DatabaseConnection.getConnection(); PreparedStatement ps=c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1,name); ps.setString(2,category); ps.setDouble(3,price); ps.setInt(4,stock); ps.setString(5,description);
            ps.executeUpdate(); try (ResultSet keys=ps.getGeneratedKeys()) { if(keys.next()) return keys.getInt(1); }
        }
        try (Connection c=DatabaseConnection.getConnection(); Statement st=c.createStatement(); ResultSet rs=st.executeQuery("SELECT last_insert_rowid()")) { return rs.next()?rs.getInt(1):-1; }
    }
    public boolean updateProduct(int id, String name, String category, double price, int stock, String description) throws SQLException {
        String sql="UPDATE products SET name=?,category=?,price=?,stock=?,description=?,updated_at=CURRENT_TIMESTAMP WHERE id=?";
        try(Connection c=DatabaseConnection.getConnection(); PreparedStatement ps=c.prepareStatement(sql)){
            ps.setString(1,name); ps.setString(2,category); ps.setDouble(3,price); ps.setInt(4,stock); ps.setString(5,description); ps.setInt(6,id); return ps.executeUpdate()==1;
        }
    }
    public boolean deleteProduct(int id) throws SQLException {
        try(Connection c=DatabaseConnection.getConnection(); PreparedStatement ps=c.prepareStatement("DELETE FROM products WHERE id=?")){ ps.setInt(1,id); return ps.executeUpdate()==1; }
    }
    public List<Product> getAllProducts() throws SQLException {
        List<Product> products=new ArrayList<>();
        try(Connection c=DatabaseConnection.getConnection(); PreparedStatement ps=c.prepareStatement("SELECT id,name,category,price,stock,description FROM products ORDER BY name"); ResultSet rs=ps.executeQuery()){
            while(rs.next()) products.add(new Product(rs.getInt("id"),rs.getString("name"),rs.getString("category"),rs.getDouble("price"),rs.getInt("stock"),rs.getString("description")));
        } return products;
    }
    public Optional<Product> findById(int id) throws SQLException {
        try(Connection c=DatabaseConnection.getConnection(); PreparedStatement ps=c.prepareStatement("SELECT id,name,category,price,stock,description FROM products WHERE id=?")){
            ps.setInt(1,id); try(ResultSet rs=ps.executeQuery()){ if(rs.next()) return Optional.of(new Product(rs.getInt("id"),rs.getString("name"),rs.getString("category"),rs.getDouble("price"),rs.getInt("stock"),rs.getString("description"))); }
        } return Optional.empty();
    }
}

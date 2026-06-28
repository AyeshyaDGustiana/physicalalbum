package com.vinyltracker;

import java.sql.*;
import java.util.ArrayList;

public class DatabaseManager {
    // Port 3306 - Check Check 1!
    private static final String URL = "jdbc:mysql://localhost:3306/vinyl_db";
    private static final String USER = "root";
    // Replace with your actual MySQL password check
    private static final String PASSWORD = "";

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    // UPGRADE: Save album, termasuk currency, main_genre, sub_genre, image_path, dan description
    public void saveAlbum(Album album) {
        // PERBAIKAN: Menambahkan kolom description ke dalam Query INSERT
        String query = "INSERT INTO albums (title, artist, format, release_year, price, currency, main_genre, sub_genre, image_path, description) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, album.getTitle());
            stmt.setString(2, album.getArtist());
            stmt.setString(3, album.getFormat());      
            stmt.setInt(4, album.getYear());           
            stmt.setDouble(5, album.getPrice());       
            stmt.setString(6, album.getCurrency());    
            stmt.setString(7, album.getMainGenre());   
            stmt.setString(8, album.getSubGenre());    
            stmt.setString(9, album.getImagePath());   
            stmt.setString(10, album.getDescription()); // <-- BARU: Set description di indeks ke-10
            
            stmt.executeUpdate();
            System.out.println("Database updated successfully.");
        } catch (SQLException e) {
            System.err.println("JDBC Error saving album: " + e.getMessage());
        }
    }

    // UPGRADE: Load albums dari DB, mencocokkan urutan Constructor 12-parameter baru
    public ArrayList<Album> getAllAlbums() {
        ArrayList<Album> list = new ArrayList<>();
        String query = "SELECT * FROM albums";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                // PERBAIKAN: Memanggil Constructor Album Baru dengan 12 Parameter (Termasuk description)
                Album album = new Album(
                    rs.getInt("id"),
                    rs.getString("title"),
                    rs.getString("artist"),
                    rs.getString("format"),       
                    rs.getInt("release_year"),
                    rs.getDouble("price"),
                    rs.getString("currency"),     
                    rs.getString("main_genre"),   
                    rs.getString("sub_genre"),    
                    rs.getString("borrower"),
                    rs.getString("image_path"),    
                    rs.getString("description")    // <-- BARU: Ambil kolom description dari database
                );
                list.add(album);
            }
        } catch (SQLException e) {
            System.err.println("JDBC Error loading albums: " + e.getMessage());
        }
        return list;
    }

    // Dynamically updates a single specified column for an album
    public void updateSingleField(int id, String columnName, Object newValue) {
        String query = "UPDATE albums SET " + columnName + " = ? WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            
            // Dynamically determine data type mapping
            if (newValue instanceof String) {
                stmt.setString(1, (String) newValue);
            } else if (newValue instanceof Integer) {
                stmt.setInt(1, (Integer) newValue);
            } else if (newValue instanceof Double) {
                stmt.setDouble(1, (Double) newValue);
            }
            
            stmt.setInt(2, id);
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("Database field modified successfully!");
            } else {
                System.out.println("Error: Failed to update data field.");
            }
        } catch (SQLException e) {
            System.err.println("JDBC Error updating single field: " + e.getMessage());
        }
    }

    // Update borrowing state
    public void updateBorrowStatus(int id, String borrower) {
        String query = "UPDATE albums SET borrower = ? WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, borrower);
            stmt.setInt(2, id);
            int rows = stmt.executeUpdate();
            if (rows > 0) {
                System.out.println("Album status updated in Database.");
            }
        } catch (SQLException e) {
            System.err.println("JDBC Error updating status: " + e.getMessage());
        }
    }
    
    // Specific update for modifying or adding an image path to an existing record
    public void updateAlbumImagePath(int id, String newPath) {
        String query = "UPDATE albums SET image_path = ? WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, newPath);
            stmt.setInt(2, id);
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("Image path updated in database successfully.");
            }
        } catch (SQLException e) {
            System.err.println("JDBC Error updating album image path: " + e.getMessage());
        }
    }
    
    // UPGRADE: Update complete dataset termasuk genre baru dan deskripsi
    public void updateAlbum(Album album) {
        // PERBAIKAN: Menambahkan kolom description di Query UPDATE
        String query = "UPDATE albums SET title = ?, artist = ?, format = ?, release_year = ?, price = ?, currency = ?, main_genre = ?, sub_genre = ?, image_path = ?, description = ? WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, album.getTitle());
            stmt.setString(2, album.getArtist());
            stmt.setString(3, album.getFormat());
            stmt.setInt(4, album.getYear());
            stmt.setDouble(5, album.getPrice());
            stmt.setString(6, album.getCurrency());  
            stmt.setString(7, album.getMainGenre()); 
            stmt.setString(8, album.getSubGenre());  
            stmt.setString(9, album.getImagePath()); 
            stmt.setString(10, album.getDescription()); // <-- BARU: Set description di indeks ke-10
            stmt.setInt(11, album.getId());             // <-- Geser indeks ID menjadi ke-11
            
            stmt.executeUpdate();
            System.out.println("Database record ID " + album.getId() + " updated cleanly.");
        } catch (SQLException e) {
            System.err.println("JDBC Error editing record matching ID: " + e.getMessage());
        }
    }
    
    public void deleteAlbum(int id) {
        String query = "DELETE FROM albums WHERE id = ?";
        try (Connection conn = getConnection(); 
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setInt(1, id);
            stmt.executeUpdate();
            System.out.println("Database record ID " + id + " deleted cleanly.");
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
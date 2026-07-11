package com.vinyltracker;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class DatabaseManager {
    private static final String URL = "jdbc:mysql://localhost:3306/vinyl_db";
    private static final String USER = "vinyluser";
    private static final String PASSWORD = "123456";

    private Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
        ensureProfileColumns(conn);
        return conn;
    }

    private void ensureProfileColumns(Connection conn) {
        try {
            DatabaseMetaData meta = conn.getMetaData();
            boolean hasNickname = false;
            boolean hasProfilePicture = false;

            try (ResultSet rs = meta.getColumns(null, null, "users", "nickname")) {
                hasNickname = rs.next();
            }

            try (ResultSet rs = meta.getColumns(null, null, "users", "profile_picture")) {
                hasProfilePicture = rs.next();
            }

            if (!hasNickname || !hasProfilePicture) {
                try (Statement stmt = conn.createStatement()) {
                    if (!hasNickname) {
                        stmt.execute("ALTER TABLE users ADD COLUMN nickname VARCHAR(100) DEFAULT NULL");
                    }
                    if (!hasProfilePicture) {
                        stmt.execute("ALTER TABLE users ADD COLUMN profile_picture TEXT DEFAULT NULL");
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Warning: unable to ensure profile column migration: " + e.getMessage());
        }
    }

    public void saveAlbum(Album album) {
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
            stmt.setString(10, album.getDescription()); 
            
            stmt.executeUpdate();
            System.out.println("Database updated successfully.");
        } catch (SQLException e) {
            System.err.println("JDBC Error saving album: " + e.getMessage());
        }
    }

    public ArrayList<Album> getAllAlbums() {
        ArrayList<Album> list = new ArrayList<>();
        String query = "SELECT * FROM albums";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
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
                    rs.getString("description")    
                );
                list.add(album);
            }
        } catch (SQLException e) {
            System.err.println("JDBC Error loading albums: " + e.getMessage());
        }
        return list;
    }

    public void updateSingleField(int id, String columnName, Object newValue) {
        String query = "UPDATE albums SET " + columnName + " = ? WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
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
    
    public void updateAlbum(Album album) {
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
            stmt.setString(10, album.getDescription()); 
            stmt.setInt(11, album.getId());             
            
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

    public boolean validateUser(String username, String password) {
        String query = "SELECT * FROM users WHERE username = ? AND password = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("Error validating user: " + e.getMessage());
            return false;
        }
    }

    public boolean registerUser(String username, String password) {
        String query = "INSERT INTO users (username, password, nickname, profile_picture) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            stmt.setString(3, username);
            stmt.setString(4, "");
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Error registering user: " + e.getMessage());
            return false; 
        }
    }

    public Map<String, String> getUserProfile(String username) {
        Map<String, String> profile = new HashMap<>();
        String query = "SELECT username, nickname, profile_picture FROM users WHERE username = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String nickname = rs.getString("nickname");
                    String profilePicture = rs.getString("profile_picture");

                    profile.put("username", rs.getString("username"));
                    profile.put("nickname", nickname != null && !nickname.trim().isEmpty() ? nickname : rs.getString("username"));
                    // Menggunakan kunci 'profilePicture' (camelCase) agar serasi dengan Frontend Anda
                    profile.put("profilePicture", profilePicture != null ? profilePicture : "");
                } else {
                    profile.put("username", username);
                    profile.put("nickname", username);
                    profile.put("profilePicture", "");
                }
            }
        } catch (SQLException e) {
            System.err.println("Error loading user profile: " + e.getMessage());
            profile.put("username", username);
            profile.put("nickname", username);
            profile.put("profilePicture", "");
        }
        return profile;
    }

    public boolean updateUserProfile(String username, String nickname, String profilePicture) {
        String query = "UPDATE users SET nickname = ?, profile_picture = ? WHERE username = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, nickname != null && !nickname.trim().isEmpty() ? nickname : username);
            stmt.setString(2, profilePicture != null ? profilePicture : "");
            stmt.setString(3, username);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error updating user profile: " + e.getMessage());
            return false;
        }
    }
}
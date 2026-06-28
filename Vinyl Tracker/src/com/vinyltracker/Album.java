package com.vinyltracker;

/**
 * Enhanced OOP Model: Album.java
 * Encapsulates media properties including physical format type, genres, and custom descriptions.
 */
public class Album {
    private int id;
    private String title;
    private String artist;
    private String format;    // Vinyl, Cassette, CD
    private int year;
    private double price;
    private String currency;  
    private String mainGenre; 
    private String subGenre;  
    private String borrower;  // Null if available
    private String imagePath; // Local file system path to cover art (JPG/PNG)
    private String description; // <-- DITAMBAHKAN UNTUK DESKRIPSI KUSTOM USER

    // 1. REQUIRED FOR JAVALIN/JACKSON WEB JSON PARSING
    public Album() {
        
    }

    // 2. UPDATED CONSTRUCTOR: For creating a new album from the web input form
    public Album(String title, String artist, String format, int year, double price, String currency, String mainGenre, String subGenre, String imagePath, String description) {
        this.title = title;
        this.artist = artist;
        this.format = format;
        this.year = year;
        this.price = (price < 0) ? 0.0 : price;
        this.currency = currency; 
        this.mainGenre = mainGenre; 
        this.subGenre = subGenre;   
        this.borrower = null; 
        this.imagePath = imagePath;
        this.description = description; // <-- DITAMBAHKAN
    }

    // 3. UPDATED CONSTRUCTOR: For reading complete records out of the database
    public Album(int id, String title, String artist, String format, int year, double price, String currency, String mainGenre, String subGenre, String borrower, String imagePath, String description) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.format = format;
        this.year = year;
        this.price = (price < 0) ? 0.0 : price;
        this.currency = currency; 
        this.mainGenre = mainGenre; 
        this.subGenre = subGenre;   
        this.borrower = borrower;
        this.imagePath = imagePath;
        this.description = description; // <-- DITAMBAHKAN
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getArtist() { return artist; }
    public void setArtist(String artist) { this.artist = artist; }

    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getMainGenre() { return mainGenre; }
    public void setMainGenre(String mainGenre) { this.mainGenre = mainGenre; }

    public String getSubGenre() { return subGenre; }
    public void setSubGenre(String subGenre) { this.subGenre = subGenre; }

    public String getBorrower() { return borrower; }
    public void setBorrower(String borrower) { this.borrower = borrower; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    // GETTER & SETTER BARU UNTUK DESKRIPSI
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isLent() {
        return borrower != null && !borrower.trim().isEmpty();
    }

    @Override
    public String toString() {
        String status = isLent() ? "[Lent to: " + borrower + "]" : "[Available]";
        return String.format("ID: %d | '%s' by %s (%s) (%d) - %.2f %s | Genre: %s (%s) | Description: %s %s", 
                id, title, artist, format, year, price, currency, mainGenre, subGenre, description, status);
    }
}
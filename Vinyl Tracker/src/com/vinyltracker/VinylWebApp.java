package com.vinyltracker;


import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import java.io.File;
import java.util.ArrayList;

public class VinylWebApp {
    private static DatabaseManager db = new DatabaseManager();

    public static void main(String[] args) {
        // Start the web server on local port 8080
        Javalin app = Javalin.create(config -> {
            // Tells the server to host static HTML/CSS files out of a directory called "public" or root folder
            config.staticFiles.add(staticFiles -> {
                staticFiles.hostedPath = "/";
                staticFiles.directory = "./"; // Reads index.html from project folder root
                staticFiles.location = Location.EXTERNAL;
            });
        }).start(8081);

        System.out.println("🚀 Web Application Server live at: http://localhost:8081");

        // API ROUTE: Send all albums as JSON to the frontend
        app.get("/api/albums", ctx -> {
            ArrayList<Album> collection = db.getAllAlbums();
            ctx.json(collection); 
        });

        // API ROUTE: Receive new album details from frontend and save to MySQL
        app.post("/api/albums", ctx -> {
            Album newAlbum = ctx.bodyAsClass(Album.class);
            db.saveAlbum(newAlbum);
            ctx.status(201).result("Album appended to database.");
        });

        // API ROUTE: Handle Lending records
        app.post("/api/albums/lend", ctx -> {
            int id = Integer.parseInt(ctx.queryParam("id"));
            String borrower = ctx.queryParam("borrower");
            db.updateBorrowStatus(id, borrower);
            ctx.result("Status changed to lent.");
        });

        // API ROUTE: Handle Returning records
        app.post("/api/albums/return", ctx -> {
            int id = Integer.parseInt(ctx.queryParam("id"));
            db.updateBorrowStatus(id, null);
            ctx.result("Status changed to available.");
        });

        // API ROUTE: Safely stream cover arts from your local computer storage to the web page
        app.get("/api/image", ctx -> {
            String path = ctx.queryParam("path");
            if (path == null || path.trim().isEmpty()) {
                ctx.status(400).result("Path parameter missing");
                return;
            }

            // If it's a web link URL, redirect the browser to load it directly
            if (path.startsWith("http://") || path.startsWith("https://")) {
                ctx.redirect(path);
                return;
            }

            // Otherwise, treat it as a local system file path
            File file = new File("images/" + path);
            
            if (file.exists()) {
                ctx.contentType("image/jpeg");
                ctx.result(new java.io.FileInputStream(file));
            } else {
                ctx.status(404).result("Local image file not found at: " + file.getAbsolutePath());
            }
        });
        
     // API ROUTE: Receive edited values from frontend and update MySQL record entries
     // API ROUTE: Receive edited values from frontend and update MySQL record entries
        app.put("/api/albums", ctx -> {
            Album updatedData = ctx.bodyAsClass(Album.class);
            db.updateAlbum(updatedData);
            ctx.status(200).result("Record altered successfully.");
        });
        
     // API ROUTE: Delete an album by its ID path parameter
     // Add this route handler to VinylWebApp.java
     // Paste this inside your route registration section in VinylWebApp.java
        app.delete("/api/albums/{id}", ctx -> {
            // Extract the ID from the URL path parameter
            int id = Integer.parseInt(ctx.pathParam("id"));
            
            // Call the database delete method we fixed earlier
            db.deleteAlbum(id);
            
            // Send back a 200 OK so the frontend knows it was successful
            ctx.status(200).result("Album deleted cleanly");
        });
    }
}
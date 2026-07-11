package com.vinyltracker;

import io.javalin.Javalin;
import io.javalin.http.UploadedFile;
import io.javalin.http.staticfiles.Location;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Map;

public class VinylWebApp {
    private static DatabaseManager db = new DatabaseManager();

    public static void main(String[] args) {
        // Start the web server on local port 8081
        Javalin app = Javalin.create(config -> {
            config.staticFiles.add(staticFiles -> {
                staticFiles.hostedPath = "/";
                staticFiles.directory = "./";
                staticFiles.location = Location.EXTERNAL;
            });

            // PERBAIKAN UTAMA: Mengizinkan akses dari 127.0.0.1 maupun localhost
            config.bundledPlugins.enableCors(cors -> {
                cors.addRule(rule -> {
                    rule.allowHost("http://127.0.0.1:5500", "http://localhost:5500");
                });
            });
        }).start(8081);

        System.out.println("🚀 Web Application Server live at: http://localhost:8081");

        // ===========================================================
        // 🔥 API ROUTE: PROSES VALIDASI LOGIN (DARI DATABASE)
        // ===========================================================
        app.post("/api/login", ctx -> {
            Map<String, String> credentials = ctx.bodyAsClass(Map.class);
            String username = credentials.get("username");
            String password = credentials.get("password");

            if (db.validateUser(username, password)) {
                ctx.status(200).json(Map.of("username", username, "message", "Login Successful"));
            } else {
                ctx.status(401).result("Unauthorized: Invalid credentials");
            }
        });

        // ===========================================================
        // 🔥 API ROUTE: AMBIL DATA PROFIL USER (GET)
        // ===========================================================
        app.get("/api/profile", ctx -> {
            String username = ctx.queryParam("username");
            if (username == null || username.trim().isEmpty()) {
                ctx.status(400).result("Username is required.");
                return;
            }
            ctx.json(db.getUserProfile(username));
        });

        // ===========================================================
        // 🔥 API ROUTE: UPDATE DATA PROFIL USER (POST - SINKRON DENGAN FRONTEND)
        // ===========================================================
        app.post("/api/profile", ctx -> {
            String username = null;
            String nickname = null;
            String profilePicture = null;
            UploadedFile uploadedFile = null;

            String contentType = ctx.header("Content-Type");
            if (contentType != null && contentType.toLowerCase().startsWith("multipart/form-data")) {
                username = ctx.formParam("username");
                nickname = ctx.formParam("nickname");
                profilePicture = ctx.formParam("profilePicture");
                uploadedFile = ctx.uploadedFile("profilePictureFile");
            } else {
                String jsonBody = ctx.body();
                com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                Map<String, String> profile;

                try {
                    profile = mapper.readValue(jsonBody, new com.fasterxml.jackson.core.type.TypeReference<Map<String, String>>() {});
                    username = profile.get("username");
                    nickname = profile.get("nickname");
                    profilePicture = profile.get("profilePicture");
                    if (profilePicture == null) {
                        profilePicture = profile.get("profile_picture");
                    }
                } catch (Exception e) {
                    ctx.status(400).result("Invalid JSON format.");
                    return;
                }
            }

            if (username == null || username.trim().isEmpty()) {
                ctx.status(400).result("Username is required.");
                return;
            }

            if (uploadedFile != null && uploadedFile.filename() != null && !uploadedFile.filename().trim().isEmpty()) {
                File uploadDir = new File("images/profile_uploads");
                if (!uploadDir.exists()) {
                    uploadDir.mkdirs();
                }

                String safeBaseName = username.replaceAll("[^a-zA-Z0-9._-]", "_");
                String extension = "";
                String originalName = uploadedFile.filename();
                int lastDot = originalName.lastIndexOf('.');
                if (lastDot >= 0 && lastDot < originalName.length() - 1) {
                    extension = originalName.substring(lastDot);
                }

                String storedFileName = safeBaseName + "_" + System.currentTimeMillis() + extension;
                File targetFile = new File(uploadDir, storedFileName);

                try (InputStream in = uploadedFile.content()) {
                    Files.copy(in, Path.of(targetFile.getAbsolutePath()), StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception e) {
                    ctx.status(500).result("Failed to save uploaded avatar: " + e.getMessage());
                    return;
                }

                profilePicture = "profile_uploads/" + storedFileName;
            }

            if (profilePicture == null) {
                profilePicture = "";
            }

            boolean updated = db.updateUserProfile(username, nickname, profilePicture);
            if (updated) {
                ctx.status(200).json(db.getUserProfile(username));
            } else {
                ctx.status(409).result("Unable to update profile.");
            }
        });

        // ===========================================================
        // 🔥 API ROUTE BARU: PROSES DAFTAR AKUN (SIGN UP)
        // ===========================================================
        app.post("/api/signup", ctx -> {
            Map<String, String> credentials = ctx.bodyAsClass(Map.class);
            String username = credentials.get("username");
            String password = credentials.get("password");

            if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
                ctx.status(400).result("Username and password cannot be empty.");
                return;
            }

            // Daftarkan ke database melalui DatabaseManager
            boolean isSuccess = db.registerUser(username, password);
            if (isSuccess) {
                ctx.status(201).result("User registered successfully.");
            } else {
                ctx.status(409).result("Username is already taken.");
            }
        });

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

            if (path.startsWith("http://") || path.startsWith("https://")) {
                ctx.redirect(path);
                return;
            }

            File file = new File("images/" + path);
            
            if (file.exists()) {
                String lowerPath = path.toLowerCase();
                if (lowerPath.endsWith(".png")) {
                    ctx.contentType("image/png");
                } else if (lowerPath.endsWith(".gif")) {
                    ctx.contentType("image/gif");
                } else if (lowerPath.endsWith(".webp")) {
                    ctx.contentType("image/webp");
                } else {
                    ctx.contentType("image/jpeg");
                }
                ctx.result(new java.io.FileInputStream(file));
            } else {
                ctx.status(404).result("Local image file not found at: " + file.getAbsolutePath());
            }
        });
        
        app.put("/api/albums", ctx -> {
            Album updatedData = ctx.bodyAsClass(Album.class);
            db.updateAlbum(updatedData);
            ctx.status(200).result("Record altered successfully.");
        });
        
        app.delete("/api/albums/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            db.deleteAlbum(id);
            ctx.status(200).result("Album deleted cleanly");
        });
    }
}
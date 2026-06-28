package com.vinyltracker;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.util.ArrayList;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JTextArea; // BARU: Untuk deskripsi kustom panjang
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

public class VinylTrackerApp extends JFrame {
    /**
     * */
    private static final long serialVersionUID = 1L;

    private static DatabaseManager db = new DatabaseManager();
    
    // GUI Component Declarations
    private JTable albumTable;
    private DefaultTableModel tableModel;
    
    // Form Inputs
    private JTextField txtTitle, txtArtist, txtYear, txtPrice, txtSearch;
    private JTextArea txtDescription; // BARU: Text area input deskripsi
    private JLabel lblImagePreview, lblPersistentImage; 
    private JButton btnBrowse; 
    private String selectedImagePath = null; 
    
    // Command Controls
    private JButton btnAdd, btnEdit, btnLend, btnReturn, btnSearch;

    public VinylTrackerApp() {
        // 1. Initialize Frame settings
        setTitle("Vinyl Collection Tracker Dashboard with Cover Art & Descriptions");
        setSize(1150, 750); // Sedikit disesuaikan agar menampung kolom deskripsi baru
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null); 
        setLayout(new BorderLayout(10, 10));

        // =========================================================
        // TOP LAYOUT AREA - Data Grid & Persistent Image Frame
        // =========================================================
        JPanel topPanel = new JPanel(new BorderLayout(5, 5));

        String[] columns = {"ID", "Album Title", "Artist", "Year", "Price", "Main Genre", "Sub Genre", "Status"};
        tableModel = new DefaultTableModel(columns, 0);
        albumTable = new JTable(tableModel);

        JScrollPane scrollPane = new JScrollPane(albumTable);
        topPanel.add(scrollPane, BorderLayout.CENTER);

        // Persistent Dynamic Image Panel (Top Right)
        JPanel persistentImagePanel = new JPanel();
        persistentImagePanel.setPreferredSize(new Dimension(300, 300));
        persistentImagePanel.setLayout(new FlowLayout(FlowLayout.CENTER));
        TitledBorder border = BorderFactory.createTitledBorder("Album Cover Preview");
        border.setTitleJustification(TitledBorder.CENTER);
        persistentImagePanel.setBorder(border);

        lblPersistentImage = new JLabel(); 
        lblPersistentImage.setHorizontalAlignment(SwingConstants.CENTER);
        lblPersistentImage.setVerticalAlignment(SwingConstants.CENTER);
        lblPersistentImage.setIcon(new ImageIcon(new ImageIcon("path/to/default_image_placeholder.png").getImage().getScaledInstance(280, 280, Image.SCALE_SMOOTH)));
        persistentImagePanel.add(lblPersistentImage);
        topPanel.add(persistentImagePanel, BorderLayout.EAST);

        add(topPanel, BorderLayout.CENTER);

        // =========================================================
        // BOTTOM LAYOUT AREA - Input Form & Control Panel
        // =========================================================
        JPanel bottomPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10)); 
        
        // Create Input Form Panel
        JPanel formPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        formPanel.add(new JLabel("Title:"));
        txtTitle = new JTextField(10); formPanel.add(txtTitle);
        
        formPanel.add(new JLabel("Artist:"));
        txtArtist = new JTextField(10); formPanel.add(txtArtist);
        
        formPanel.add(new JLabel("Year:"));
        txtYear = new JTextField(4); formPanel.add(txtYear);
        
        formPanel.add(new JLabel("Price ($):"));
        txtPrice = new JTextField(4); formPanel.add(txtPrice);

        // BARU: Input Deskripsi di sebelah panel harga
        formPanel.add(new JLabel("Description:"));
        txtDescription = new JTextArea(2, 12);
        txtDescription.setLineWrap(true);
        txtDescription.setWrapStyleWord(true);
        JScrollPane descScroll = new JScrollPane(txtDescription);
        descScroll.setPreferredSize(new Dimension(140, 35));
        formPanel.add(descScroll);

        // Image Input Block
        formPanel.add(new JLabel("Cover:"));
        btnBrowse = new JButton("Browse...");
        formPanel.add(btnBrowse);

        lblImagePreview = new JLabel(); 
        lblImagePreview.setPreferredSize(new Dimension(40, 40));
        lblImagePreview.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        formPanel.add(lblImagePreview);

        // Create Controls & Search Panel
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        btnAdd = new JButton("Add Album");
        btnEdit = new JButton("Edit Selected Field");
        btnLend = new JButton("Lend Record");
        btnReturn = new JButton("Return Record");
        
        txtSearch = new JTextField(12);
        btnSearch = new JButton("Recursive Search");
        
        controlPanel.add(btnAdd);
        controlPanel.add(btnEdit);
        controlPanel.add(btnLend);
        controlPanel.add(btnReturn);
        controlPanel.add(new JLabel(" | Search (Recursive):"));
        controlPanel.add(txtSearch);
        controlPanel.add(btnSearch);

        bottomPanel.add(formPanel);
        bottomPanel.add(controlPanel);
        add(bottomPanel, BorderLayout.SOUTH);

        // =========================================================
        // EXECUTION & EVENTS
        // =========================================================
        setupEventActions();
        refreshTableData();
    }

    private void refreshTableData() {
        tableModel.setRowCount(0); 
        ArrayList<Album> list = db.getAllAlbums();
        for (Album a : list) {
            String status = a.isLent() ? "Lent: " + a.getBorrower() : "Available";
            Object[] row = {a.getId(), a.getTitle(), a.getArtist(), a.getYear(), "$" + a.getPrice(), a.getMainGenre(), a.getSubGenre(), status};
            tableModel.addRow(row);
        }
    }

    private void setupEventActions() {
        // EVENT: SELECTION TRACKING ON THE JTABLE
        albumTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                int selectedRow = albumTable.getSelectedRow();
                if (selectedRow != -1) {
                    int id = (int) tableModel.getValueAt(selectedRow, 0);
                    ArrayList<Album> currentList = db.getAllAlbums();
                    for (Album a : currentList) {
                        if (a.getId() == id) {
                            String imagePathString = a.getImagePath();
                            updateImageFrame(imagePathString, lblPersistentImage, 280, 280);
                            
                            // Tampilkan deskripsi album terpilih ke input field teks di form bawah jika ada
                            txtDescription.setText(a.getDescription() != null ? a.getDescription() : "");
                            break; 
                        }
                    }
                }
            }
        });

        // ACTION: BROWSE LOCAL IMAGES
        btnBrowse.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JFileChooser fileChooser = new JFileChooser();
                fileChooser.setDialogTitle("Select Album Cover Image");
                FileNameExtensionFilter filter = new FileNameExtensionFilter("Image Files", "jpg", "jpeg", "png");
                fileChooser.setFileFilter(filter);

                int result = fileChooser.showOpenDialog(null);
                if (result == JFileChooser.APPROVE_OPTION) {
                    File selectedFile = fileChooser.getSelectedFile();
                    selectedImagePath = selectedFile.getAbsolutePath(); 
                    updateImageFrame(selectedImagePath, lblImagePreview, 40, 40);
                }
            }
        });

        // ACTION: ADD ALBUM 
        btnAdd.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String title = txtTitle.getText().trim();
                String artist = txtArtist.getText().trim();
                String yearStr = txtYear.getText().trim();
                String priceStr = txtPrice.getText().trim();
                String description = txtDescription.getText().trim(); // BARU: Mengambil input deskripsi

                if (title.isEmpty() || artist.isEmpty() || yearStr.isEmpty() || priceStr.isEmpty()) {
                    JOptionPane.showMessageDialog(null, "Error: Standard information fields (Title, Artist, Year, Price) are required.");
                    return;
                }

                if (!Pattern.matches("^\\d{4}$", yearStr)) {
                    JOptionPane.showMessageDialog(null, "RegEx Error: Year format must be exactly 4 digits (YYYY).");
                    return;
                }

                try {
                    int year = Integer.parseInt(yearStr);
                    double price = Double.parseDouble(priceStr);

                    // PERBAIKAN: Menggunakan constructor 10-parameter baru Album(..., description) agar terlempar dengan aman ke backend database!
                    Album newAlbum = new Album(title, artist, "Vinyl", year, price, "USD", "General", "None", selectedImagePath, description);
                    db.saveAlbum(newAlbum);
                    refreshTableData(); 
                    clearInputs();
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(null, "Invalid price number. Try again.");
                }
            }
        });

        // ACTION: FIELD-SPECIFIC EDIT 
        btnEdit.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int selectedRow = albumTable.getSelectedRow();
                if (selectedRow == -1) {
                    JOptionPane.showMessageDialog(null, "Please select an album row from the table first to edit!");
                    return;
                }

                int id = (int) tableModel.getValueAt(selectedRow, 0);

                // Menambahkan opsi "Description" ke dialog pilihan edit
                String[] options = {"Title", "Artist", "Release Year", "Price", "Main Genre", "Sub Genre", "Description", "Album Cover Image"};
                int choice = JOptionPane.showOptionDialog(null, "Which field would you like to edit?", 
                        "Edit Field Selection", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);

                if (choice == -1) return; 

                if (choice >= 0 && choice <= 6) {
                    String newValue = JOptionPane.showInputDialog("Enter the new value:");
                    if (newValue == null || newValue.trim().isEmpty()) return;

                    switch (choice) {
                        case 0: db.updateSingleField(id, "title", newValue); break;
                        case 1: db.updateSingleField(id, "artist", newValue); break;
                        case 2:
                            if (Pattern.matches("^\\d{4}$", newValue.trim())) {
                                db.updateSingleField(id, "release_year", Integer.parseInt(newValue.trim()));
                            } else {
                                JOptionPane.showMessageDialog(null, "RegEx Validation failed! Year must be 4 digits.");
                            }
                            break;
                        case 3:
                            try {
                                double price = Double.parseDouble(newValue.trim());
                                if (price < 0) price = 0.0;
                                db.updateSingleField(id, "price", price);
                            } catch (NumberFormatException ex) {
                                JOptionPane.showMessageDialog(null, "Invalid currency number.");
                            }
                            break;
                        case 4: db.updateSingleField(id, "main_genre", newValue); break; 
                        case 5: db.updateSingleField(id, "sub_genre", newValue); break;  
                        case 6: db.updateSingleField(id, "description", newValue); break; // <-- BARU: Edit deskripsi database lewat dialog tunggal
                    }
                } 
                else if (choice == 7) { // Indeks digeser ke 7 untuk Album Cover Image
                    JFileChooser fileChooser = new JFileChooser();
                    fileChooser.setDialogTitle("Select New Album Cover for Existing Record");
                    FileNameExtensionFilter filter = new FileNameExtensionFilter("Image Files", "jpg", "jpeg", "png");
                    fileChooser.setFileFilter(filter);

                    int result = fileChooser.showOpenDialog(null);
                    if (result == JFileChooser.APPROVE_OPTION) {
                        File selectedFile = fileChooser.getSelectedFile();
                        String editImagePath = selectedFile.getAbsolutePath();
                        db.updateAlbumImagePath(id, editImagePath);
                    }
                }
                
                refreshTableData();
                albumTable.clearSelection();
            }
        });

        // ACTION: LEND ALBUM
        btnLend.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int selectedRow = albumTable.getSelectedRow();
                if (selectedRow == -1) {
                    JOptionPane.showMessageDialog(null, "Select a record first.");
                    return;
                }
                int id = (int) tableModel.getValueAt(selectedRow, 0);
                String friend = JOptionPane.showInputDialog("Enter borrower name:");
                if (friend != null && !friend.trim().isEmpty()) {
                    db.updateBorrowStatus(id, friend);
                    refreshTableData();
                }
            }
        });

        // ACTION: RETURN ALBUM
        btnReturn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int selectedRow = albumTable.getSelectedRow();
                if (selectedRow == -1) {
                    JOptionPane.showMessageDialog(null, "Select a record first.");
                    return;
                }
                int id = (int) tableModel.getValueAt(selectedRow, 0);
                db.updateBorrowStatus(id, null);
                refreshTableData();
            }
        });

        // ACTION: RECURSIVE SEARCH
        btnSearch.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String query = txtSearch.getText().trim().toLowerCase();
                if (query.isEmpty()) {
                    refreshTableData(); 
                    return;
                }

                ArrayList<Album> allAlbums = db.getAllAlbums();
                ArrayList<Album> filteredResults = new ArrayList<>();
                
                searchHelperRecursion(allAlbums, query, 0, filteredResults);

                tableModel.setRowCount(0);
                for (Album a : filteredResults) {
                    String status = a.isLent() ? "Lent: " + a.getBorrower() : "Available";
                    Object[] row = {a.getId(), a.getTitle(), a.getArtist(), a.getYear(), "$" + a.getPrice(), a.getMainGenre(), a.getSubGenre(), status};
                    tableModel.addRow(row);
                }
            }
        });
    }

    private static void searchHelperRecursion(ArrayList<Album> list, String query, int index, ArrayList<Album> output) {
        if (index >= list.size()) return;
        
        Album a = list.get(index);
        if (a.getTitle().toLowerCase().contains(query) || 
            a.getArtist().toLowerCase().contains(query) || 
            String.valueOf(a.getYear()).contains(query) ||
            (a.getMainGenre() != null && a.getMainGenre().toLowerCase().contains(query)) || 
            (a.getSubGenre() != null && a.getSubGenre().toLowerCase().contains(query)) ||
            (a.getDescription() != null && a.getDescription().toLowerCase().contains(query))) { // BARU: Pencarian mencakup deskripsi
            output.add(a);
        }
        searchHelperRecursion(list, query, index + 1, output);
    }

    private void updateImageFrame(String path, JLabel targetLabel, int width, int height) {
        if (path == null || path.isEmpty()) {
            targetLabel.setIcon(null); 
            return;
        }
        try {
            ImageIcon rawIcon = new ImageIcon(path);
            Image rawImage = rawIcon.getImage();
            Image scaledImage = rawImage.getScaledInstance(width, height, Image.SCALE_SMOOTH);
            targetLabel.setIcon(new ImageIcon(scaledImage));
        } catch (Exception ex) {
            System.err.println("Error rendering cover image at path: " + path);
            targetLabel.setIcon(null); 
        }
    }

    private void clearInputs() {
        txtTitle.setText("");
        txtArtist.setText("");
        txtYear.setText("");
        txtPrice.setText("");
        txtDescription.setText(""); // BARU
        lblImagePreview.setIcon(null); 
        selectedImagePath = null; 
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new VinylTrackerApp().setVisible(true);
            }
        });
    }
}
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
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

public class VinylTrackerApp extends JFrame {
    /**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	private static DatabaseManager db = new DatabaseManager();
    
    // GUI Component Declarations
    private JTable albumTable;
    private DefaultTableModel tableModel;
    
    // Form Inputs
    private JTextField txtTitle, txtArtist, txtYear, txtPrice, txtSearch;
    private JLabel lblImagePreview, lblPersistentImage; // NEW - Image preview holders
    private JButton btnBrowse; // NEW - Button to select image
    private String selectedImagePath = null; // Holds the path temporarily before save
    
    // Command Controls
    private JButton btnAdd, btnEdit, btnLend, btnReturn, btnSearch;

    public VinylTrackerApp() {
        // 1. Initialize Frame settings
        setTitle("Vinyl Collection Tracker Dashboard with Cover Art");
        setSize(1100, 700); // Expanded size to fit images
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null); 
        setLayout(new BorderLayout(10, 10));

        // =========================================================
        // TOP LAYOUT AREA - Data Grid & Persistent Image Frame
        // =========================================================
        JPanel topPanel = new JPanel(new BorderLayout(5, 5));

        // Create the Table
        String[] columns = {"ID", "Album Title", "Artist", "Year", "Price", "Status"};
        tableModel = new DefaultTableModel(columns, 0);
        albumTable = new JTable(tableModel);
        // We need to store the raw image path strings in memory, but we will hide this column from the visual table view
        // The path strings will sit on the server-side memory stack in the ArrayList<Album>.

        JScrollPane scrollPane = new JScrollPane(albumTable);
        topPanel.add(scrollPane, BorderLayout.CENTER);

        // NEW: Persistent Dynamic Image Panel (Top Right)
        JPanel persistentImagePanel = new JPanel();
        persistentImagePanel.setPreferredSize(new Dimension(300, 300));
        persistentImagePanel.setLayout(new FlowLayout(FlowLayout.CENTER));
        TitledBorder border = BorderFactory.createTitledBorder("Album Cover Preview");
        border.setTitleJustification(TitledBorder.CENTER);
        persistentImagePanel.setBorder(border);

        lblPersistentImage = new JLabel(); // The frame that will load images dynamically
        lblPersistentImage.setHorizontalAlignment(SwingConstants.CENTER);
        lblPersistentImage.setVerticalAlignment(SwingConstants.CENTER);
        // Default "No Image Found" Icon - replace with your own placeholder image path if needed
        lblPersistentImage.setIcon(new ImageIcon(new ImageIcon("path/to/default_image_placeholder.png").getImage().getScaledInstance(280, 280, Image.SCALE_SMOOTH)));
        persistentImagePanel.add(lblPersistentImage);
        topPanel.add(persistentImagePanel, BorderLayout.EAST);

        add(topPanel, BorderLayout.CENTER);

        // =========================================================
        // BOTTOM LAYOUT AREA - Input Form & Control Panel
        // =========================================================
        JPanel bottomPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10)); // Internal spacing
        
        // UPGRADE: Create Input Form Panel with NEW image selection features
        JPanel formPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        formPanel.add(new JLabel("Title:"));
        txtTitle = new JTextField(12); formPanel.add(txtTitle);
        
        formPanel.add(new JLabel("Artist:"));
        txtArtist = new JTextField(12); formPanel.add(txtArtist);
        
        formPanel.add(new JLabel("Year (YYYY):"));
        txtYear = new JTextField(5); formPanel.add(txtYear);
        
        formPanel.add(new JLabel("Price ($):"));
        txtPrice = new JTextField(5); formPanel.add(txtPrice);

        // NEW: Image Input Block
        formPanel.add(new JLabel("Cover:"));
        btnBrowse = new JButton("Browse JPG/PNG...");
        formPanel.add(btnBrowse);

        lblImagePreview = new JLabel(); // Small input preview square
        lblImagePreview.setPreferredSize(new Dimension(40, 40));
        lblImagePreview.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        formPanel.add(lblImagePreview);

        // UPGRADE: Create Controls & Search Panel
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

    /**
     * Helper Method: Refreshes the visual JTable data grid.
     * It does *not* display image path strings in the grid view, keeping the view clean.
     * Image paths are stored upstream in the list memory cache.
     */
    private void refreshTableData() {
        tableModel.setRowCount(0); // Wipe grid clear
        ArrayList<Album> list = db.getAllAlbums();
        for (Album a : list) {
            String status = a.isLent() ? "Lent: " + a.getBorrower() : "Available";
            // Columns displayed in the JTable Grid View
            Object[] row = {a.getId(), a.getTitle(), a.getArtist(), a.getYear(), "$" + a.getPrice(), status};
            tableModel.addRow(row);
        }
    }

    /**
     * UPGRADE: Setup core UI event logic wiring.
     * Features added for image browsing and dynamic data selection changes.
     */
    private void setupEventActions() {
        // NEW EVENT: ENABLE DYNAMIC SELECTION TRACKING ON THE JTABLE
        // When you click on a row, we grab its ID, find that Album in the memory list cache, 
        // read its imagePath string, and update the persistent image frame.
        albumTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                int selectedRow = albumTable.getSelectedRow();
                if (selectedRow != -1) {
                    // Grab database ID from selected row's column 0
                    int id = (int) tableModel.getValueAt(selectedRow, 0);
                    
                    // We need to fetch the complete album list again to find that specific object and its imagePath property (encapsulation)
                    ArrayList<Album> currentList = db.getAllAlbums();
                    
                    for (Album a : currentList) {
                        if (a.getId() == id) {
                            String imagePathString = a.getImagePath();
                            // Call our dynamic drawer method to update the top-right frame
                            updateImageFrame(imagePathString, lblPersistentImage, 280, 280);
                            break; 
                        }
                    }
                }
            }
        });

        // NEW ACTION: BROWSE LOCAL IMAGES
        // Uses JFileChooser to select a JPG/PNG and update the "Add Form" input preview.
        btnBrowse.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JFileChooser fileChooser = new JFileChooser();
                fileChooser.setDialogTitle("Select Album Cover Image");
                // RegEx style filter forcing selection of only common image formats
                FileNameExtensionFilter filter = new FileNameExtensionFilter("Image Files", "jpg", "jpeg", "png");
                fileChooser.setFileFilter(filter);

                int result = fileChooser.showOpenDialog(null);
                if (result == JFileChooser.APPROVE_OPTION) {
                    File selectedFile = fileChooser.getSelectedFile();
                    selectedImagePath = selectedFile.getAbsolutePath(); // Save path string for later database insert
                    
                    // Instant Visual feedback: Update the small input preview square
                    updateImageFrame(selectedImagePath, lblImagePreview, 40, 40);
                }
            }
        });

        // UPGRADE ACTION: ADD ALBUM (Now handling Image Path encapsulation)
        btnAdd.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String title = txtTitle.getText().trim();
                String artist = txtArtist.getText().trim();
                String yearStr = txtYear.getText().trim();
                String priceStr = txtPrice.getText().trim();

                // Basic validation block
                if (title.isEmpty() || artist.isEmpty() || yearStr.isEmpty() || priceStr.isEmpty()) {
                    JOptionPane.showMessageDialog(null, "Error: Standard information fields (Title, Artist, Year, Price) are required.");
                    return;
                }

                // Regular Expression validation (remains active concept safeguard)
                if (!Pattern.matches("^\\d{4}$", yearStr)) {
                    JOptionPane.showMessageDialog(null, "RegEx Error: Year format must be exactly 4 digits (YYYY).");
                    return;
                }

                try {
                    int year = Integer.parseInt(yearStr);
                    double price = Double.parseDouble(priceStr);

                    // UPGRADE: Push the new selectedImagePath string downstream to the upgraded OOP model
                    Album newAlbum = new Album(title, artist, year, price, selectedImagePath);
                    db.saveAlbum(newAlbum);
                    refreshTableData(); // Instant visual refresh
                    clearInputs();
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(null, "Invalid price number. Try again.");
                }
            }
        });

     // ACTION: FIELD-SPECIFIC EDIT (Upgraded to handle existing album cover updates)
        btnEdit.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int selectedRow = albumTable.getSelectedRow();
                if (selectedRow == -1) {
                    JOptionPane.showMessageDialog(null, "Please select an album row from the table first to edit!");
                    return;
                }

                int id = (int) tableModel.getValueAt(selectedRow, 0);

                // UPGRADE: Added "Album Cover Image" to the options matrix
                String[] options = {"Title", "Artist", "Release Year", "Price", "Album Cover Image"};
                int choice = JOptionPane.showOptionDialog(null, "Which field would you like to edit?", 
                        "Edit Field Selection", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);

                if (choice == -1) return; // Closed prompt box

                // If they chose columns 0, 1, 2, or 3, handle them with standard input text boxes
                if (choice >= 0 && choice <= 3) {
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
                    }
                } 
                // NEW CHOICE CASE: User selected option 4 ("Album Cover Image")
                else if (choice == 4) {
                    JFileChooser fileChooser = new JFileChooser();
                    fileChooser.setDialogTitle("Select New Album Cover for Existing Record");
                    FileNameExtensionFilter filter = new FileNameExtensionFilter("Image Files", "jpg", "jpeg", "png");
                    fileChooser.setFileFilter(filter);

                    int result = fileChooser.showOpenDialog(null);
                    if (result == JFileChooser.APPROVE_OPTION) {
                        File selectedFile = fileChooser.getSelectedFile();
                        String editImagePath = selectedFile.getAbsolutePath();
                        
                        // Push path directly downstream to our new database targeting method
                        db.updateAlbumImagePath(id, editImagePath);
                    }
                }
                
                // Refresh the interface view so changes register instantly
                refreshTableData();
                
                // Force JTable selection trigger to refresh and show the newly linked picture in the preview frame right away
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

        // ACTION: RECURSIVE SEARCH (Remains active algorithmic safeguard)
        btnSearch.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String query = txtSearch.getText().trim().toLowerCase();
                if (query.isEmpty()) {
                    refreshTableData(); // Default view
                    return;
                }

                ArrayList<Album> allAlbums = db.getAllAlbums();
                ArrayList<Album> filteredResults = new ArrayList<>();
                
                // Call explicit recursive stack frame logic engine
                searchHelperRecursion(allAlbums, query, 0, filteredResults);

                // Re-render display using only recursive matches
                tableModel.setRowCount(0);
                for (Album a : filteredResults) {
                    String status = a.isLent() ? "Lent: " + a.getBorrower() : "Available";
                    Object[] row = {a.getId(), a.getTitle(), a.getArtist(), a.getYear(), "$" + a.getPrice(), status};
                    tableModel.addRow(row);
                }
            }
        });
    }

    /**
     * Core Algorithm: Recursive search logic (Explicitly required banking standard concept).
     * Breaks down complex filter tasks via stack frame recursion.
     */
    private static void searchHelperRecursion(ArrayList<Album> list, String query, int index, ArrayList<Album> output) {
        // Base Case: Stop if index boundary reached
        if (index >= list.size()) return;
        
        // Match logic over lowercased fuzzy search variables
        Album a = list.get(index);
        if (a.getTitle().toLowerCase().contains(query) || 
            a.getArtist().toLowerCase().contains(query) || 
            String.valueOf(a.getYear()).contains(query)) {
            // Found a structural match, append to output list
            output.add(a);
        }
        // Recursive Step: Increment frame counter, call itself
        searchHelperRecursion(list, query, index + 1, output);
    }

    /**
     * New Helper: The Dynamic Image Scaler.
     * Java Swing handles the data stream, resizes it dynamically in memory (RAM), 
     * and sets it as an icon on the targeted label, regardless of the original photo's aspect ratio.
     */
    private void updateImageFrame(String path, JLabel targetLabel, int width, int height) {
        if (path == null || path.isEmpty()) {
            targetLabel.setIcon(null); // Clear image frame
            return;
        }
        try {
            // Load file into memory stream
            ImageIcon rawIcon = new ImageIcon(path);
            Image rawImage = rawIcon.getImage();
            
            // Scaler Algorithm: SMOOTH produces high-quality resizing
            Image scaledImage = rawImage.getScaledInstance(width, height, Image.SCALE_SMOOTH);
            
            // Set the new memory object as the label's icon
            targetLabel.setIcon(new ImageIcon(scaledImage));
        } catch (Exception ex) {
            System.err.println("Error rendering cover image at path: " + path);
            targetLabel.setIcon(null); // Clear image frame if path is broken
        }
    }

    private void clearInputs() {
        txtTitle.setText("");
        txtArtist.setText("");
        txtYear.setText("");
        txtPrice.setText("");
        lblImagePreview.setIcon(null); // Reset visual preview frame
        selectedImagePath = null; // Clear path memory cache
    }

    public static void main(String[] args) {
        // Invoke Swing event thread drawing standard frame layout
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new VinylTrackerApp().setVisible(true);
            }
        });
    }
}
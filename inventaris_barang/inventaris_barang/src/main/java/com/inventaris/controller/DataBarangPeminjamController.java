// ================================================================
// File: src/main/java/com/inventaris/controller/DataBarangPeminjamController.java
// NEW CONTROLLER: Visual catalog dengan keranjang peminjaman
// ================================================================
package com.inventaris.controller;

import com.inventaris.Main;
import com.inventaris.dao.BarangDAO;
import com.inventaris.dao.InstansiDAO;
import com.inventaris.model.Barang;
import com.inventaris.model.CartItem;
import com.inventaris.model.User;
import com.inventaris.util.AlertUtil;
import com.inventaris.util.LogActivityUtil;
import com.inventaris.util.SessionManager;
import java.io.File;
import java.io.InputStream;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.net.URL;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import javafx.collections.FXCollections;

/**
 * DataBarangPeminjamController
 * Visual catalog dengan filter & shopping cart style
 */
public class DataBarangPeminjamController implements Initializable {
    
    // ============================================================
    // FXML FIELDS
    // ============================================================
    @FXML private VBox sidebarMenu;
    @FXML private Button btnDashboard;
    @FXML private Button btnBarang;
    @FXML private Button btnPeminjaman;
    @FXML private Button btnLaporan;
    @FXML private Button btnLogout;
    @FXML private Button btnUser;
    @FXML private TextField txtSearch;
    @FXML private Label cartBadge;
    @FXML private Label lblTotalBarang;
    @FXML private Label lblResultCount;
    
    // Filters
    @FXML private ComboBox<String> filterLembaga;
    @FXML private ComboBox<String> filterBEM;
    @FXML private ComboBox<String> filterHimpunan;
    @FXML private ComboBox<String> filterUKM;
    @FXML private ComboBox<String> sortCombo;
    
    // Catalog Grid
    @FXML private FlowPane catalogGrid;
    @FXML private VBox emptyState;
    
    // ============================================================
    // FIELDS
    // ============================================================
    
    private final BarangDAO barangDAO = new BarangDAO();
    private final SessionManager sessionManager = SessionManager.getInstance();
    private int idInstansi;
    private List<Barang> allBarang = new ArrayList<>();
    private List<Barang> filteredBarang = new ArrayList<>();
    private List<CartItem> cart = new ArrayList<>();
    
    // ============================================================
    // INITIALIZATION
    // ============================================================
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Load filters
        loadFilters();
        
        // Load barang data
        loadAllBarang();
        
        // Setup listeners
        setupListeners();
        
        // Initial display
        applyFiltersAndDisplay();
        
        System.out.println("✅ DataBarang (Peminjam) initialized");
    }
    
    /**
     * Load filter dropdown options
     */
    private void loadFilters() {
    InstansiDAO dao = new InstansiDAO();

    // LEBAHGA
    filterLembaga.getItems().clear();
    filterLembaga.getItems().add("Semua");
    filterLembaga.getItems().addAll(dao.getByKategori("LEMBAGA"));
    filterLembaga.setValue("Semua");

    // BEM
    filterBEM.getItems().clear();
    filterBEM.getItems().add("Semua");
    filterBEM.getItems().addAll(dao.getByKategori("BEM"));
    filterBEM.setValue("Semua");

    // Himpunan
    filterHimpunan.getItems().clear();
    filterHimpunan.getItems().add("Semua");
    filterHimpunan.getItems().addAll(dao.getByKategori("HIMPUNAN"));
    filterHimpunan.setValue("Semua");

    // UKM
    filterUKM.getItems().clear();
    filterUKM.getItems().add("Semua");
    filterUKM.getItems().addAll(dao.getByKategori("UKM"));
    filterUKM.setValue("Semua");

    // Sort
    sortCombo.setValue("Terbaru");
}

    
    /**
     * Setup change listeners
     */
    private void setupListeners() {
        // Auto-filter on combo change
        filterLembaga.setOnAction(e -> applyFiltersAndDisplay());
        filterBEM.setOnAction(e -> applyFiltersAndDisplay());
        filterHimpunan.setOnAction(e -> applyFiltersAndDisplay());
        filterUKM.setOnAction(e -> applyFiltersAndDisplay());
        sortCombo.setOnAction(e -> applyFiltersAndDisplay());
        
        // Search on enter
        txtSearch.setOnKeyPressed(e -> {
            if (e.getCode().toString().equals("ENTER")) {
                handleSearch();
            }
        });
    }
    
    
    
    public void searchBarang(String keyword) {
    txtSearch.setText(keyword);

    filteredBarang = allBarang.stream()
        .filter(b -> b.getNamaBarang().toLowerCase().contains(keyword.toLowerCase())
                  || b.getKodeBarang().toLowerCase().contains(keyword.toLowerCase()))
        .collect(Collectors.toList());

    displayCatalog();
}

    public int getIdInstansi() { return idInstansi; }
    public void setIdInstansi(int i) { this.idInstansi = i; }
    // ============================================================
    // DATA LOADING
    // ============================================================
    
    /**
     * Load all available barang
     */
    private void loadAllBarang() {
        try {
            allBarang = barangDAO.getAvailable();
            lblTotalBarang.setText(allBarang.size() + " items");
            
        } catch (Exception e) {
            AlertUtil.showError("Error", "Gagal memuat data barang!");
            e.printStackTrace();
        }
    }
    
    /**
     * Apply filters and display results
     */
    private void applyFiltersAndDisplay() {
    filteredBarang = new ArrayList<>(allBarang);

    // Siapkan DAO (reuse 1x, bukan spam object baru)
    InstansiDAO dao = new InstansiDAO();

    // Ambil pilihan instansi berdasarkan prioritas dropdown
    String selected = null;

    if (!"Semua".equals(filterLembaga.getValue())) {
        selected = filterLembaga.getValue();
    } else if (!"Semua".equals(filterBEM.getValue())) {
        selected = filterBEM.getValue();
    } else if (!"Semua".equals(filterHimpunan.getValue())) {
        selected = filterHimpunan.getValue();
    } else if (!"Semua".equals(filterUKM.getValue())) {
        selected = filterUKM.getValue();
    }

    // Filter instansi berdasarkan ID
    if (selected != null) {
        int instansiId = dao.getIdByNama(selected);

        filteredBarang = filteredBarang.stream()
            .filter(b -> b.getIdInstansi() != null && b.getIdInstansi() == instansiId)
            .collect(Collectors.toList());
    }

    // Search
    String searchTerm = txtSearch.getText().trim().toLowerCase();
    if (!searchTerm.isEmpty()) {
        filteredBarang = filteredBarang.stream()
            .filter(b -> b.getNamaBarang().toLowerCase().contains(searchTerm)
                      || b.getKodeBarang().toLowerCase().contains(searchTerm))
            .collect(Collectors.toList());
    }

    // Sorting
    String sort = sortCombo.getValue();
    switch (sort) {
        case "Nama A-Z":
            filteredBarang.sort(Comparator.comparing(Barang::getNamaBarang));
            break;
        case "Nama Z-A":
            filteredBarang.sort(Comparator.comparing(Barang::getNamaBarang).reversed());
            break;
        case "Stok Terbanyak":
            filteredBarang.sort(Comparator.comparingInt(Barang::getJumlahTersedia).reversed());
            break;
        default:
            // "Terbaru" sudah ditangani sort bawaan SQL (ORDER BY created_at DESC)
            break;
    }

    displayCatalog();
}


    
    /**
     * Display barang in catalog grid
     */
    private void displayCatalog() {
    catalogGrid.getChildren().clear();

    boolean isEmpty = filteredBarang.isEmpty();
    emptyState.setVisible(isEmpty);
    
    lblResultCount.setText(
        "Menampilkan " + (isEmpty ? 0 : filteredBarang.size()) + " barang"
    );

    if (isEmpty) return;

    for (Barang barang : filteredBarang) {
        catalogGrid.getChildren().add(createBarangCard(barang));
    }
}

    /**
     * Create visual card for each barang
     */
   
// ... method lainnya ...

private VBox createBarangCard(Barang barang) {
    VBox card = new VBox(10);
    card.setAlignment(Pos.TOP_CENTER);
    card.setPrefSize(220, 320);
    card.setStyle(
        "-fx-background-color: white; " +
        "-fx-background-radius: 15; " +
        "-fx-padding: 15; " +
        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 10, 0, 0, 2);"
    );

    // --- IMAGE LOAD ---
    ImageView imageView = new ImageView();
    imageView.setFitWidth(180);
    imageView.setFitHeight(140);
    imageView.setPreserveRatio(true);

    Image image = null;
    String imagePath = barang.getFotoUrl(); // dari database

    if (imagePath != null && !imagePath.isBlank()) {
        try {
            if (imagePath.startsWith("http://") || imagePath.startsWith("https://")) {
                // Load dari URL
                image = new Image(imagePath, true);
            } else {
                // Load dari resources project
                InputStream is = getClass().getResourceAsStream(imagePath);
                if (is != null) {
                    image = new Image(is);
                } else {
                    System.out.println("Gambar tidak ditemukan di resources: " + imagePath);
                }
            }
        } catch (Exception e) {
            System.out.println("Failed to load image: " + e.getMessage());
        }
    }

    // fallback placeholder jika gagal
    if (image == null) {
        InputStream placeholder = getClass().getResourceAsStream("/images/barang/placeholder.png");
        if (placeholder != null) {
            image = new Image(placeholder);
        } else {
            System.out.println("Placeholder image tidak ditemukan!");
        }
    }

    imageView.setImage(image);
    imageView.setStyle("-fx-background-radius: 10;");

    // --- OTHER COMPONENTS ---
    Label nameLbl = new Label(barang.getNamaBarang());
    nameLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
    nameLbl.setWrapText(true);
    nameLbl.setMaxWidth(180);

    HBox stokBox = new HBox(5);
    stokBox.setAlignment(Pos.CENTER);
    Label stokLbl = new Label("Stok: " + barang.getJumlahTersedia());
    stokLbl.setStyle("-fx-font-size: 12px;");

    Label ownerLbl = new Label("Pemilik: " + (barang.getNamaPemilik() != null ? barang.getNamaPemilik() : "Umum"));
    ownerLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #666;");

    Button btnAdd = new Button("➕ Tambah ke Keranjang");
    btnAdd.setMaxWidth(Double.MAX_VALUE);
    btnAdd.setStyle(
        "-fx-background-color: #6A5436; " +
        "-fx-text-fill: white; " +
        "-fx-background-radius: 8; " +
        "-fx-cursor: hand; " +
        "-fx-font-weight: bold;"
    );
    btnAdd.setOnAction(e -> showAddToCartDialog(barang));

    card.getChildren().addAll(imageView, nameLbl, stokBox, ownerLbl, btnAdd);

    return card;
}




    
    // ============================================================
    // CART OPERATIONS
    // ============================================================
    
    /**
     * Show dialog to add item to cart
     */
    private void showAddToCartDialog(Barang barang) {
        Dialog<CartItem> dialog = new Dialog<>();
        dialog.setTitle("Tambah ke Keranjang");
        dialog.setHeaderText("Atur peminjaman: " + barang.getNamaBarang());
        
        // Dialog content
        VBox content = new VBox(15);
        content.setPadding(new Insets(20));
        
        // Jumlah
        HBox jumlahBox = new HBox(10);
        jumlahBox.setAlignment(Pos.CENTER_LEFT);
        Label lblJumlah = new Label("Jumlah:");
        Spinner<Integer> spinnerJumlah = new Spinner<>(1, barang.getJumlahTersedia(), 1);
        spinnerJumlah.setEditable(true);
        spinnerJumlah.setPrefWidth(100);
        Label lblStok = new Label("(Tersedia: " + barang.getJumlahTersedia() + ")");
        lblStok.setStyle("-fx-text-fill: #666;");
        jumlahBox.getChildren().addAll(lblJumlah, spinnerJumlah, lblStok);
        
        // Tanggal Pinjam
        HBox tglPinjamBox = new HBox(10);
        tglPinjamBox.setAlignment(Pos.CENTER_LEFT);
        Label lblTglPinjam = new Label("Tgl Pinjam:");
        DatePicker dpPinjam = new DatePicker(LocalDate.now());
        tglPinjamBox.getChildren().addAll(lblTglPinjam, dpPinjam);
        
        // Tanggal Kembali
        HBox tglKembaliBox = new HBox(10);
        tglKembaliBox.setAlignment(Pos.CENTER_LEFT);
        Label lblTglKembali = new Label("Tgl Kembali:");
        DatePicker dpKembali = new DatePicker(LocalDate.now().plusDays(7));
        tglKembaliBox.getChildren().addAll(lblTglKembali, dpKembali);
        
        content.getChildren().addAll(jumlahBox, tglPinjamBox, tglKembaliBox);
        dialog.getDialogPane().setContent(content);
        
        // Buttons
        ButtonType btnOk = new ButtonType("Tambahkan", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnOk, ButtonType.CANCEL);
        
        // Result converter
        dialog.setResultConverter(buttonType -> {
            if (buttonType == btnOk) {
                CartItem item = new CartItem();
                item.setBarang(barang);
                item.setJumlahPinjam(spinnerJumlah.getValue());
                item.setTglPinjam(dpPinjam.getValue());
                item.setTglKembali(dpKembali.getValue());
                return item;
            }
            return null;
        });
        
        // Show and process
        dialog.showAndWait().ifPresent(this::addToCart);
    }
    
    /**
     * Add item to cart
     */
    private void addToCart(CartItem item) {
        // Validate
        if (!item.isValid()) {
            AlertUtil.showWarning("Validasi", item.getValidationError());
            return;
        }
        
        // Check if already in cart
        Optional<CartItem> existing = cart.stream()
            .filter(c -> c.getBarang().getIdBarang() == item.getBarang().getIdBarang())
            .findFirst();
        
        if (existing.isPresent()) {
            AlertUtil.showWarning("Duplikat", "Barang sudah ada di keranjang!");
            return;
        }
        
        // Add to cart
        cart.add(item);
        updateCartBadge();
        
        AlertUtil.showSuccess("Berhasil", 
            item.getBarang().getNamaBarang() + " ditambahkan ke keranjang!");
    }
    
    /**
     * Update cart badge count
     */
    private void updateCartBadge() {
        cartBadge.setText(String.valueOf(cart.size()));
        cartBadge.setVisible(cart.size() > 0);
    }
    
    /**
     * Show cart (navigate to peminjaman tab)
     */
    @FXML
    private void handleShowCart() {
        if (cart.isEmpty()) {
            AlertUtil.showInfo("Keranjang Kosong", "Belum ada barang di keranjang");
            return;
        }
        
        // Pass cart to peminjaman controller
        // Store in session or use singleton pattern
        CartManager.getInstance().setCart(cart);
        
        // Navigate
        Main.loadContent("Peminjaman.fxml");
    }
    
    // ============================================================
    // EVENT HANDLERS
    // ============================================================
    
    @FXML
    private void handleSearch() {
        applyFiltersAndDisplay();
    }
    
    @FXML
    private void handleLogout() {
        if (AlertUtil.showLogoutConfirmation()) {
            User currentUser = sessionManager.getCurrentUser();
            if (currentUser != null) {
                LogActivityUtil.logLogout(currentUser.getUsername(), currentUser.getRole());
            }
            
            sessionManager.logout();
            Main.showLoginScreen();
        }
    } 
    
    
    
    @FXML
    private void handleApplyFilter() {
        applyFiltersAndDisplay();
    }
    
    @FXML
    private void handleResetFilter() {
        filterLembaga.setValue("Semua");
        filterBEM.setValue("Semua");
        filterHimpunan.setValue("Semua");
        filterUKM.setValue("Semua");
        txtSearch.clear();
        sortCombo.setValue("Terbaru");
        applyFiltersAndDisplay();
    }
    
    @FXML
    private void handleDashboard() {
        Main.showDashboard();
    }
    
    @FXML
    private void handlePeminjaman() {
        Main.loadContent("Peminjaman.fxml");
    }
    
    @FXML
    private void handleLaporan() {
        Main.loadContent("Laporan.fxml");
    }
}

/**
 * CartManager - Singleton untuk share cart data
 */
class CartManager {
    private static CartManager instance;
    private List<CartItem> cart = new ArrayList<>();
    
    private CartManager() {}
    
    public static CartManager getInstance() {
        if (instance == null) {
            instance = new CartManager();
        }
        return instance;
    }
    
    public List<CartItem> getCart() {
        return cart;
    }
    
    public void setCart(List<CartItem> cart) {
        this.cart = cart;
    }
    
    public void clearCart() {
        cart.clear();
    }
}

package employeeManagement;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.*;
import java.text.DecimalFormat;
import java.util.*;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Modern Employee Management System with enhanced UI/UX
 * Features: Clean design, better readability, smooth interactions, modern color palette
 */
public class EmployeeManagementSystem extends JFrame {

    private static final long serialVersionUID = 1L;

    // Modern color palette
    private static final Color PRIMARY_COLOR = new Color(79, 70, 229);      // Indigo
    private static final Color PRIMARY_DARK = new Color(67, 56, 202);
    private static final Color SECONDARY_COLOR = new Color(236, 72, 153);   // Pink
    private static final Color BACKGROUND = new Color(249, 250, 251);       // Light gray
    private static final Color CARD_BG = Color.WHITE;
    private static final Color TEXT_PRIMARY = new Color(17, 24, 39);
    private static final Color TEXT_SECONDARY = new Color(107, 114, 128);
    private static final Color BORDER_COLOR = new Color(229, 231, 235);
    private static final Color SUCCESS_COLOR = new Color(34, 197, 94);
    private static final Color DANGER_COLOR = new Color(239, 68, 68);
    private static final Color TABLE_HEADER_BG = new Color(243, 244, 246);
    private static final Color TABLE_ROW_EVEN = Color.WHITE;
    private static final Color TABLE_ROW_ODD = new Color(249, 250, 251);
    private static final Color TABLE_SELECTED = new Color(224, 231, 255);

    // --- Database helper ---
    static class Db {
        private static final String DB_FILE = "employees.db";
        private static final String URL = "jdbc:sqlite:" + DB_FILE;

        static Connection getConnection() throws SQLException {
            return DriverManager.getConnection(URL);
        }

        static void init() {
            String sql = "CREATE TABLE IF NOT EXISTS employees ("
                    + "id TEXT PRIMARY KEY,"
                    + "name TEXT NOT NULL,"
                    + "position TEXT,"
                    + "department TEXT,"
                    + "salary REAL"
                    + ");";
            try (Connection c = getConnection(); Statement s = c.createStatement()) {
                s.execute(sql);
            } catch (SQLException e) {
                e.printStackTrace();
                showInitError(e);
            }
        }

        static Path getDbPath() {
            return Path.of(DB_FILE);
        }

        private static void showInitError(SQLException e) {
            SwingUtilities.invokeLater(() -> showModernError("Database Initialization Error", 
                "Unable to initialize database: " + e.getMessage()));
        }
    }

    // --- DAO using SQLite ---
    static class EmployeeDAO {

        public Vector<Vector<Object>> findAll() {
            Vector<Vector<Object>> rows = new Vector<>();
            String sql = "SELECT id, name, position, department, salary FROM employees ORDER BY id";
            try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Vector<Object> row = new Vector<>();
                    row.add(rs.getString("id"));
                    row.add(rs.getString("name"));
                    row.add(rs.getString("position"));
                    row.add(rs.getString("department"));
                    row.add(rs.getDouble("salary"));
                    rows.add(row);
                }
            } catch (SQLException e) {
                showError(e);
            }
            return rows;
        }

        public Vector<Vector<Object>> search(String field, String q) {
            Vector<Vector<Object>> rows = new Vector<>();
            String sql = "SELECT id, name, position, department, salary FROM employees WHERE " + field + " LIKE ? ORDER BY id";
            try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, "%" + q + "%");
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Vector<Object> row = new Vector<>();
                        row.add(rs.getString("id"));
                        row.add(rs.getString("name"));
                        row.add(rs.getString("position"));
                        row.add(rs.getString("department"));
                        row.add(rs.getDouble("salary"));
                        rows.add(row);
                    }
                }
            } catch (SQLException e) {
                showError(e);
            }
            return rows;
        }

        public boolean add(String id, String name, String position, String department, double salary) {
            String sql = "INSERT INTO employees(id,name,position,department,salary) VALUES (?,?,?,?,?)";
            try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, id);
                ps.setString(2, name);
                ps.setString(3, position);
                ps.setString(4, department);
                ps.setDouble(5, salary);
                ps.executeUpdate();
                return true;
            } catch (SQLException e) {
                showError(e);
                return false;
            }
        }

        public boolean update(String id, String name, String position, String department, double salary) {
            String sql = "UPDATE employees SET name=?, position=?, department=?, salary=? WHERE id=?";
            try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, name);
                ps.setString(2, position);
                ps.setString(3, department);
                ps.setDouble(4, salary);
                ps.setString(5, id);
                int affected = ps.executeUpdate();
                return affected > 0;
            } catch (SQLException e) {
                showError(e);
                return false;
            }
        }

        public boolean delete(String id) {
            String sql = "DELETE FROM employees WHERE id = ?";
            try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, id);
                int affected = ps.executeUpdate();
                return affected > 0;
            } catch (SQLException e) {
                showError(e);
                return false;
            }
        }

        public boolean exists(String id) {
            String sql = "SELECT 1 FROM employees WHERE id = ? LIMIT 1";
            try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            } catch (SQLException e) {
                showError(e);
                return false;
            }
        }

        public void exportToCsv(Path path, Vector<Vector<Object>> rows) throws IOException {
            try (BufferedWriter bw = Files.newBufferedWriter(path)) {
                bw.write("id,name,position,department,salary");
                bw.newLine();
                DecimalFormat df = new DecimalFormat("0.00");
                for (Vector<Object> row : rows) {
                    StringJoiner sj = new StringJoiner(",");
                    sj.add(escape(String.valueOf(row.get(0))));
                    sj.add(escape(String.valueOf(row.get(1))));
                    sj.add(escape(String.valueOf(row.get(2))));
                    sj.add(escape(String.valueOf(row.get(3))));
                    double sal = 0;
                    try { sal = Double.parseDouble(String.valueOf(row.get(4))); } catch (Exception ignored) {}
                    sj.add(df.format(sal));
                    bw.write(sj.toString());
                    bw.newLine();
                }
            }
        }

        public int importFromCsv(Path path) throws IOException {
            int count = 0;
            if (!Files.exists(path)) return 0;
            try (BufferedReader br = Files.newBufferedReader(path); Connection c = Db.getConnection()) {
                String header = br.readLine();
                String line;
                String sql = "INSERT OR REPLACE INTO employees(id,name,position,department,salary) VALUES (?,?,?,?,?)";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    while ((line = br.readLine()) != null) {
                        String[] parts = splitCsv(line);
                        if (parts.length < 5) continue;
                        ps.setString(1, unescape(parts[0]));
                        ps.setString(2, unescape(parts[1]));
                        ps.setString(3, unescape(parts[2]));
                        ps.setString(4, unescape(parts[3]));
                        double sal = 0;
                        try { sal = Double.parseDouble(parts[4]); } catch (NumberFormatException ignored) {}
                        ps.setDouble(5, sal);
                        ps.executeUpdate();
                        count++;
                    }
                }
            } catch (SQLException e) {
                showError(e);
            }
            return count;
        }

        public int getTotalEmployees() {
            String sql = "SELECT COUNT(*) AS cnt FROM employees";
            try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("cnt");
            } catch (SQLException e) { showError(e); }
            return 0;
        }

        public double getAverageSalary() {
            String sql = "SELECT AVG(salary) AS avg FROM employees";
            try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble("avg");
            } catch (SQLException e) { showError(e); }
            return 0;
        }

        public String getNextEmpId() {
            String sql = "SELECT id FROM employees";
            int max = 0;
            Pattern p = Pattern.compile("(\\d+)");
            try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String id = rs.getString("id");
                    if (id == null) continue;
                    Matcher m = p.matcher(id);
                    int localMax = 0;
                    while (m.find()) {
                        try { localMax = Math.max(localMax, Integer.parseInt(m.group(1))); } catch (NumberFormatException ignored) {}
                    }
                    max = Math.max(max, localMax);
                }
            } catch (SQLException e) { showError(e); }
            int next = max + 1;
            return String.format("EMP%04d", next);
        }

        private void showError(SQLException e) {
            e.printStackTrace();
            SwingUtilities.invokeLater(() -> showModernError("Database Error", e.getMessage()));
        }

        private static String escape(String s) {
            if (s == null) return "";
            if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
                return "\"" + s.replace("\"", "\"\"") + "\"";
            }
            return s;
        }

        private static String unescape(String s) {
            s = s.trim();
            if (s.startsWith("\"") && s.endsWith("\"")) {
                s = s.substring(1, s.length() - 1).replace("\"\"", "\"");
            }
            return s;
        }

        private static String[] splitCsv(String line) {
            List<String> parts = new ArrayList<>();
            StringBuilder cur = new StringBuilder();
            boolean inQuotes = false;
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                if (c == '"') {
                    if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else {
                        inQuotes = !inQuotes;
                    }
                } else if (c == ',' && !inQuotes) {
                    parts.add(cur.toString());
                    cur.setLength(0);
                } else {
                    cur.append(c);
                }
            }
            parts.add(cur.toString());
            return parts.toArray(new String[0]);
        }
    }

    // --- GUI fields ---
    private final EmployeeDAO dao = new EmployeeDAO();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Name", "Position", "Department", "Salary"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(tableModel);

    private final JTextField tfId = createStyledTextField();
    private final JTextField tfName = createStyledTextField();
    private final JTextField tfPosition = createStyledTextField();
    private final JTextField tfDepartment = createStyledTextField();
    private final JTextField tfSalary = createStyledTextField();
    private final JTextField tfSearch = createStyledTextField();

    private final JComboBox<String> cbField = new JComboBox<>(new String[]{"id", "name", "department"});
    private final JLabel lblTotal = createStatsLabel("0");
    private final JLabel lblAvgSalary = createStatsLabel("$0.00");
    private final JCheckBox cbAutoId = new JCheckBox("Auto-generate ID");
    private final JLabel statusLabel = new JLabel("Ready");

    private static final Path CSV_FILE = Path.of("employees.csv");

    public EmployeeManagementSystem() {
        super("Employee Management System");

        // Set system look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1500, 900);
        setLocationRelativeTo(null);
        
        // Main container with background
        JPanel mainContainer = new JPanel(new BorderLayout(0, 0));
        mainContainer.setBackground(BACKGROUND);
        setContentPane(mainContainer);

        Db.init();

        // Create modern menu bar
        setJMenuBar(createModernMenuBar());

        // Header panel
        mainContainer.add(createHeaderPanel(), BorderLayout.NORTH);

        // Content area with form and table
        JPanel contentArea = new JPanel(new BorderLayout(16, 16));
        contentArea.setBackground(BACKGROUND);
        contentArea.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Left side: Form and actions
        JPanel leftPanel = createFormPanel();
        leftPanel.setPreferredSize(new Dimension(400, 0));
        contentArea.add(leftPanel, BorderLayout.WEST);

        // Right side: Table
        contentArea.add(createTablePanel(), BorderLayout.CENTER);

        mainContainer.add(contentArea, BorderLayout.CENTER);

        // Footer with status and stats
        mainContainer.add(createFooterPanel(), BorderLayout.SOUTH);

        // Setup listeners
        setupListeners();

        // Initial load
        refreshTable();
        if (dao.getTotalEmployees() == 0 && Files.exists(CSV_FILE)) {
            try {
                int imported = dao.importFromCsv(CSV_FILE);
                if (imported > 0) {
                    showModernSuccess("Import Successful", 
                        "Imported " + imported + " records from employees.csv");
                }
            } catch (IOException ex) {
                // ignore
            }
            refreshTable();
        }

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveAllToCsv();
            }
        });

        if (cbAutoId.isSelected()) tfId.setText(dao.getNextEmpId());
    }

    private JMenuBar createModernMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        menuBar.setBackground(CARD_BG);
        menuBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));
        menuBar.setPreferredSize(new Dimension(0, 40));

        JMenu fileMenu = new JMenu("File");
        fileMenu.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JMenuItem miImport = createMenuItem("Import CSV...", "📥");
        JMenuItem miExport = createMenuItem("Export CSV...", "📤");
        JMenuItem miBackup = createMenuItem("Backup Database...", "💾");
        JMenuItem miExit = createMenuItem("Exit", "🚪");

        fileMenu.add(miImport);
        fileMenu.add(miExport);
        fileMenu.addSeparator();
        fileMenu.add(miBackup);
        fileMenu.addSeparator();
        fileMenu.add(miExit);

        miImport.addActionListener(_ -> onImport());
        miExport.addActionListener(_ -> onExport());
        miBackup.addActionListener(_ -> onBackup());
        miExit.addActionListener(_ -> { saveAllToCsv(); System.exit(0); });

        menuBar.add(fileMenu);
        return menuBar;
    }

    private JMenuItem createMenuItem(String text, String icon) {
        JMenuItem item = new JMenuItem(icon + "  " + text);
        item.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        return item;
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY_COLOR);
        header.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel title = new JLabel("Employee Management");
        title.setFont(new Font("Segoe UI", Font.BOLD, 28));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Manage your team efficiently");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitle.setForeground(new Color(224, 231, 255));

        JPanel titlePanel = new JPanel(new GridLayout(2, 1, 0, 4));
        titlePanel.setOpaque(false);
        titlePanel.add(title);
        titlePanel.add(subtitle);

        header.add(titlePanel, BorderLayout.WEST);

        return header;
    }

    private JPanel createFormPanel() {
        JPanel container = new JPanel(new BorderLayout(0, 16));
        container.setBackground(BACKGROUND);

        // Form card (same card you had)
        JPanel formCard = createCard();
        formCard.setLayout(new BorderLayout(0, 20));

        JLabel formTitle = new JLabel("Employee Details");
        formTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        formTitle.setForeground(TEXT_PRIMARY);
        formTitle.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        formCard.add(formTitle, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(8, 0, 8, 0);
        c.weightx = 1;

        int row = 0;

        // ID field with auto-generate checkbox
        c.gridx = 0; c.gridy = row++;
        form.add(createFieldLabel("Employee ID"), c);

        c.gridy = row++;
        JPanel idPanel = new JPanel(new BorderLayout(8, 0));
        idPanel.setOpaque(false);
        tfId.setPreferredSize(new Dimension(0, 38));
        idPanel.add(tfId, BorderLayout.CENTER);
        cbAutoId.setSelected(true);
        cbAutoId.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cbAutoId.setOpaque(false);
        idPanel.add(cbAutoId, BorderLayout.EAST);
        form.add(idPanel, c);

        // Name
        c.gridy = row++;
        form.add(createFieldLabel("Full Name *"), c);
        c.gridy = row++;
        tfName.setPreferredSize(new Dimension(0, 38));
        form.add(tfName, c);

        // Position
        c.gridy = row++;
        form.add(createFieldLabel("Position"), c);
        c.gridy = row++;
        tfPosition.setPreferredSize(new Dimension(0, 38));
        form.add(tfPosition, c);

        // Department
        c.gridy = row++;
        form.add(createFieldLabel("Department"), c);
        c.gridy = row++;
        tfDepartment.setPreferredSize(new Dimension(0, 38));
        form.add(tfDepartment, c);

        // Salary
        c.gridy = row++;
        form.add(createFieldLabel("Salary"), c);
        c.gridy = row++;
        tfSalary.setPreferredSize(new Dimension(0, 38));
        form.add(tfSalary, c);

        formCard.add(form, BorderLayout.CENTER);

        // Make the formCard scrollable: wrap in JScrollPane with only vertical scroll when needed
        JScrollPane formScroll = new JScrollPane(formCard,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.getVerticalScrollBar().setUnitIncrement(16); // smoother scroll
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.setOpaque(false);
        formScroll.getViewport().setOpaque(false);
        // Ensure the scrollpane doesn't grab the full width — leave action buttons visible below
        formScroll.setPreferredSize(new Dimension(400, 420));

        container.add(formScroll, BorderLayout.CENTER);

        // Action buttons (keep visible at bottom of left panel)
        JPanel actionsCard = createCard();
        actionsCard.setLayout(new GridLayout(2, 2, 12, 12));
        JButton btnAdd = createPrimaryButton("Add");
        JButton btnUpdate = createSecondaryButton("Update");
        JButton btnDelete = createDangerButton("Delete");
        JButton btnClear = createSecondaryButton("Clear");
        actionsCard.add(btnAdd);
        actionsCard.add(btnUpdate);
        actionsCard.add(btnDelete);
        actionsCard.add(btnClear);

        btnAdd.addActionListener(_ -> onAdd());
        btnUpdate.addActionListener(_ -> onUpdate());
        btnDelete.addActionListener(_ -> onDelete());
        btnClear.addActionListener(_ -> onClear());

        // Manage Attendance button row (centered under actions)
        JPanel manageRow = new JPanel(new FlowLayout(FlowLayout.CENTER));
        manageRow.setOpaque(false);
        JButton btnManage = createPrimaryButton("Manage Attendance");
        btnManage.setPreferredSize(new Dimension(220, 40));
        btnManage.addActionListener(e -> {
            Attendance a = new Attendance();
            a.setLocationRelativeTo(this);
            a.setVisible(true);
        });
        manageRow.add(btnManage);

        // Put actions into a small container at the bottom so form scrolls independently
        JPanel bottomWrapper = new JPanel(new BorderLayout());
        bottomWrapper.setOpaque(false);
        bottomWrapper.add(actionsCard, BorderLayout.NORTH); // actions at top of bottom area
        bottomWrapper.add(manageRow, BorderLayout.SOUTH);  // manage button below them
        bottomWrapper.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));

        container.add(bottomWrapper, BorderLayout.SOUTH);

        return container;
    }



    private JPanel createTablePanel() {
        JPanel container = new JPanel(new BorderLayout(0, 16));
        container.setBackground(BACKGROUND);

        // Search card
        JPanel searchCard = createCard();
        searchCard.setLayout(new BorderLayout(12, 0));

        JPanel searchLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        searchLeft.setOpaque(false);

        JLabel searchLabel = new JLabel("Search by:");
        searchLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        searchLabel.setForeground(TEXT_SECONDARY);
        searchLeft.add(searchLabel);

        cbField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cbField.setPreferredSize(new Dimension(120, 36));
        searchLeft.add(cbField);

        tfSearch.setPreferredSize(new Dimension(250, 36));
        tfSearch.putClientProperty("JTextField.placeholderText", "Type to search...");
        searchLeft.add(tfSearch);

        JButton btnSearch = createPrimaryButton("Search");
        btnSearch.setPreferredSize(new Dimension(100, 36));
        searchLeft.add(btnSearch);

        JButton btnClearSearch = createSecondaryButton("Clear");
        btnClearSearch.setPreferredSize(new Dimension(80, 36));
        searchLeft.add(btnClearSearch);

        btnSearch.addActionListener(_ -> onSearch());
        btnClearSearch.addActionListener(_ -> { tfSearch.setText(""); refreshTable(); updateStatus("Search cleared"); });

        searchCard.add(searchLeft, BorderLayout.CENTER);

        JButton btnRefresh = createSecondaryButton("⟳ Refresh");
        btnRefresh.setPreferredSize(new Dimension(110, 36));
        btnRefresh.addActionListener(_ -> { refreshTable(); updateStatus("Table refreshed"); });
        
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightPanel.setOpaque(false);
        rightPanel.add(btnRefresh);
        searchCard.add(rightPanel, BorderLayout.EAST);

        container.add(searchCard, BorderLayout.NORTH);

        // Table card
        JPanel tableCard = createCard();
        tableCard.setLayout(new BorderLayout());

        setupTable();
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(CARD_BG);
        tableCard.add(scroll, BorderLayout.CENTER);

        container.add(tableCard, BorderLayout.CENTER);

        return container;
    }

    private void setupTable() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSorter(sorter);
        table.setFillsViewportHeight(true);
        table.setRowHeight(40);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER_COLOR);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(TEXT_PRIMARY);
        table.setSelectionBackground(TABLE_SELECTED);
        table.setSelectionForeground(TEXT_PRIMARY);

        // Header styling
        JTableHeader header = table.getTableHeader();
        header.setBackground(TABLE_HEADER_BG);
        header.setForeground(TEXT_PRIMARY);
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setPreferredSize(new Dimension(0, 44));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, BORDER_COLOR));
        header.setReorderingAllowed(false);

        // Column widths
        table.getColumnModel().getColumn(0).setPreferredWidth(100);
        table.getColumnModel().getColumn(1).setPreferredWidth(200);
        table.getColumnModel().getColumn(2).setPreferredWidth(180);
        table.getColumnModel().getColumn(3).setPreferredWidth(180);
        table.getColumnModel().getColumn(4).setPreferredWidth(120);

        // Custom renderers
        table.setDefaultRenderer(Object.class, new ModernTableRenderer());
        DefaultTableCellRenderer rightRenderer = new ModernTableRenderer();
        rightRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(4).setCellRenderer(rightRenderer);
    }

    private JPanel createFooterPanel() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(CARD_BG);
        footer.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR),
            BorderFactory.createEmptyBorder(12, 20, 12, 20)
        ));

        // Status label
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        statusLabel.setForeground(TEXT_SECONDARY);
        footer.add(statusLabel, BorderLayout.WEST);

        // Stats panel
        JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 24, 0));
        statsPanel.setOpaque(false);

        JPanel totalCard = createStatCard("👥 Total Employees", lblTotal);
        JPanel avgCard = createStatCard("💰 Average Salary", lblAvgSalary);

        statsPanel.add(totalCard);
        statsPanel.add(avgCard);

        footer.add(statsPanel, BorderLayout.EAST);

        return footer;
    }

    private JPanel createStatCard(String label, JLabel valueLabel) {
        JPanel card = new JPanel(new GridLayout(2, 1, 0, 2));
        card.setOpaque(false);

        JLabel lblTitle = new JLabel(label);
        lblTitle.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblTitle.setForeground(TEXT_SECONDARY);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        valueLabel.setForeground(TEXT_PRIMARY);

        card.add(lblTitle);
        card.add(valueLabel);

        return card;
    }

    private void setupListeners() {
        table.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (e.getValueIsAdjusting()) return;
                int sel = table.getSelectedRow();
                if (sel >= 0) {
                    int modelRow = table.convertRowIndexToModel(sel);
                    tfId.setText(tableModel.getValueAt(modelRow, 0).toString());
                    tfName.setText(tableModel.getValueAt(modelRow, 1).toString());
                    tfPosition.setText(tableModel.getValueAt(modelRow, 2).toString());
                    tfDepartment.setText(tableModel.getValueAt(modelRow, 3).toString());
                    tfSalary.setText(tableModel.getValueAt(modelRow, 4).toString());
                    tfId.setEnabled(!cbAutoId.isSelected());
                }
            }
        });

        cbAutoId.addActionListener(e -> {
            boolean auto = cbAutoId.isSelected();
            tfId.setEnabled(!auto);
            if (auto && tfId.getText().trim().isEmpty()) {
                tfId.setText(dao.getNextEmpId());
            }
        });

        tfSearch.addActionListener(e -> onSearch());

        // Live search as you type
        tfSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void changedUpdate(DocumentEvent e) { search(); }
            public void removeUpdate(DocumentEvent e) { search(); }
            public void insertUpdate(DocumentEvent e) { search(); }
            private void search() {
                String q = tfSearch.getText().trim();
                if (q.isEmpty()) {
                    refreshTable();
                } else {
                    onSearch();
                }
            }
        });
    }

    // UI Helper methods
    private JPanel createCard() {
        JPanel card = new JPanel();
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1),
            BorderFactory.createEmptyBorder(20, 20, 20, 20)
        ));
        return card;
    }

    private JTextField createStyledTextField() {
        JTextField tf = new JTextField();
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tf.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        return tf;
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 13));
        label.setForeground(TEXT_PRIMARY);
        return label;
    }

    private JLabel createStatsLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 16));
        label.setForeground(TEXT_PRIMARY);
        return label;
    }

    private JButton createPrimaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(Color.BLACK);
        btn.setBackground(PRIMARY_COLOR);
        btn.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn.setBackground(PRIMARY_DARK);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn.setBackground(PRIMARY_COLOR);
            }
        });
        
        return btn;
    }

    private JButton createSecondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btn.setForeground(TEXT_PRIMARY);
        btn.setBackground(Color.BLACK);
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1),
            BorderFactory.createEmptyBorder(9, 19, 9, 19)
        ));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn.setBackground(BACKGROUND);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn.setBackground(Color.BLACK);
            }
        });
        
        return btn;
    }

    private JButton createDangerButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(Color.BLACK);
        btn.setBackground(DANGER_COLOR);
        btn.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn.setBackground(new Color(220, 38, 38));
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn.setBackground(DANGER_COLOR);
            }
        });
        
        return btn;
    }

    // Table renderer
    static class ModernTableRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, 
                boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            
            if (!isSelected) {
                c.setBackground(row % 2 == 0 ? TABLE_ROW_EVEN : TABLE_ROW_ODD);
                c.setForeground(TEXT_PRIMARY);
            }
            
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            
            // Format salary column
            if (column == 4 && value != null) {
                try {
                    double sal = Double.parseDouble(value.toString());
                    setText(String.format("$%,.2f", sal));
                } catch (NumberFormatException ignored) {}
            }
            
            return c;
        }
    }

    // Business logic methods
    private void onAdd() {
        String id = tfId.getText().trim();
        if (cbAutoId.isSelected()) id = dao.getNextEmpId();
        if (id.isEmpty()) { 
            showModernError("Validation Error", "Employee ID is required."); 
            return; 
        }
        if (!cbAutoId.isSelected() && dao.exists(id)) { 
            showModernError("Validation Error", "Employee ID already exists."); 
            return; 
        }
        String name = tfName.getText().trim();
        if (name.isEmpty()) { 
            showModernError("Validation Error", "Employee name is required."); 
            return; 
        }
        
        String pos = tfPosition.getText().trim();
        String dept = tfDepartment.getText().trim();
        double sal = parseSalary(tfSalary.getText().trim());
        
        boolean ok = dao.add(id, name, pos, dept, sal);
        if (ok) {
            refreshTable();
            clearForm();
            saveAllToCsv();
            updateStatus("Employee added successfully");
            showModernSuccess("Success", "Employee added successfully!");
            if (cbAutoId.isSelected()) tfId.setText(dao.getNextEmpId());
        }
    }

    private void onUpdate() {
        String id = tfId.getText().trim();
        if (id.isEmpty()) { 
            showModernError("Validation Error", "Please select an employee to update."); 
            return; 
        }
        String name = tfName.getText().trim();
        if (name.isEmpty()) { 
            showModernError("Validation Error", "Employee name is required."); 
            return; 
        }
        
        String pos = tfPosition.getText().trim();
        String dept = tfDepartment.getText().trim();
        double sal = parseSalary(tfSalary.getText().trim());
        
        boolean ok = dao.update(id, name, pos, dept, sal);
        if (ok) {
            refreshTable();
            clearForm();
            saveAllToCsv();
            updateStatus("Employee updated successfully");
            showModernSuccess("Success", "Employee updated successfully!");
        } else {
            showModernError("Update Failed", "Unable to update employee. Record may not exist.");
        }
    }

    private void onDelete() {
        String id = tfId.getText().trim();
        if (id.isEmpty()) { 
            showModernError("Validation Error", "Please select an employee to delete."); 
            return; 
        }
        
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to delete employee " + id + "?", 
            "Confirm Deletion", 
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);
            
        if (confirm == JOptionPane.YES_OPTION) {
            boolean ok = dao.delete(id);
            if (ok) {
                refreshTable();
                clearForm();
                saveAllToCsv();
                updateStatus("Employee deleted");
                showModernSuccess("Success", "Employee deleted successfully!");
            } else {
                showModernError("Delete Failed", "Unable to delete employee.");
            }
        }
    }

    private void onClear() {
        clearForm();
        table.clearSelection();
        updateStatus("Form cleared");
    }

    private void onSearch() {
        String field = (String) cbField.getSelectedItem();
        String q = tfSearch.getText().trim();
        if (q.isEmpty()) { 
            refreshTable(); 
            return; 
        }
        
        Vector<Vector<Object>> rows = dao.search(field, q);
        tableModel.setRowCount(0);
        for (Vector<Object> row : rows) tableModel.addRow(row);
        updateStats();
        updateStatus("Found " + rows.size() + " results");
    }

    private void onExport() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export to CSV");
        chooser.setSelectedFile(new File("employees_export.csv"));
        
        int res = chooser.showSaveDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            try {
                Vector<Vector<Object>> rows = new Vector<>();
                for (int i = 0; i < tableModel.getRowCount(); i++) {
                    Vector<Object> row = new Vector<>();
                    for (int j = 0; j < 5; j++) {
                        row.add(tableModel.getValueAt(i, j));
                    }
                    rows.add(row);
                }
                dao.exportToCsv(f.toPath(), rows);
                showModernSuccess("Export Successful", 
                    "Data exported to " + f.getName());
                updateStatus("Exported to " + f.getName());
            } catch (IOException ex) {
                showModernError("Export Failed", "Unable to export: " + ex.getMessage());
            }
        }
    }

    private void onImport() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Import from CSV");
        
        int res = chooser.showOpenDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            try {
                int imported = dao.importFromCsv(f.toPath());
                refreshTable();
                saveAllToCsv();
                showModernSuccess("Import Successful", 
                    "Imported " + imported + " records from " + f.getName());
                updateStatus("Imported " + imported + " records");
            } catch (IOException ex) {
                showModernError("Import Failed", "Unable to import: " + ex.getMessage());
            }
        }
    }

    private void onBackup() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Backup Database");
        chooser.setSelectedFile(new File("employees_backup.db"));
        
        int res = chooser.showSaveDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            try {
                Path src = Db.getDbPath();
                Files.copy(src, f.toPath(), StandardCopyOption.REPLACE_EXISTING);
                showModernSuccess("Backup Successful", 
                    "Database backed up to " + f.getName());
                updateStatus("Database backed up");
            } catch (IOException ex) {
                showModernError("Backup Failed", "Unable to backup: " + ex.getMessage());
            }
        }
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        for (Vector<Object> row : dao.findAll()) {
            tableModel.addRow(row);
        }
        updateStats();
    }

    private void updateStats() {
        int total = dao.getTotalEmployees();
        double avg = dao.getAverageSalary();
        lblTotal.setText(String.valueOf(total));
        lblAvgSalary.setText(String.format("$%,.2f", avg));
    }

    private void clearForm() {
        tfId.setText("");
        tfId.setEnabled(!cbAutoId.isSelected());
        tfName.setText("");
        tfPosition.setText("");
        tfDepartment.setText("");
        tfSalary.setText("");
        if (cbAutoId.isSelected()) {
            tfId.setText(dao.getNextEmpId());
        }
    }

    private void updateStatus(String message) {
        statusLabel.setText(message);
    }

    private double parseSalary(String s) {
        if (s == null || s.isEmpty()) return 0;
        try { 
            return Double.parseDouble(s.replace(",", "").replace("$", "")); 
        } catch (NumberFormatException e) { 
            showModernError("Invalid Input", "Invalid salary value. Using 0."); 
            return 0; 
        }
    }

    private void saveAllToCsv() {
        try {
            Vector<Vector<Object>> rows = dao.findAll();
            dao.exportToCsv(CSV_FILE, rows);
        } catch (IOException e) {
            System.err.println("Unable to save CSV: " + e.getMessage());
        }
    }

    // Modern dialog methods
    private static void showModernError(String title, String message) {
        JOptionPane.showMessageDialog(null, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private static void showModernSuccess(String title, String message) {
        JOptionPane.showMessageDialog(null, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new EmployeeManagementSystem().setVisible(true);
        });
    }
}
package employeeManagement;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/**
 * Modern Attendance Manager with salary calculations
 */
public class Attendance extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final String DB_URL = "jdbc:sqlite:employees.db";
    private static final Path EMP_CSV = Path.of("employees.csv");
    private static final Path ATT_CSV = Path.of("attendance.csv");

    // Modern color scheme
    private static final Color PRIMARY = new Color(41, 128, 185);
    private static final Color PRIMARY_DARK = new Color(31, 97, 141);
    private static final Color ACCENT = new Color(26, 188, 156);
    private static final Color DANGER = new Color(231, 76, 60);
    private static final Color WARNING = new Color(241, 196, 15);
    private static final Color BG_LIGHT = new Color(236, 240, 241);
    private static final Color BG_WHITE = Color.WHITE;
    private static final Color TEXT_DARK = new Color(44, 62, 80);
    private static final Color TEXT_LIGHT = new Color(127, 140, 141);
    
    private final DefaultTableModel tableModel = new DefaultTableModel(
        new Object[]{"ID", "Emp ID", "Date", "Status", "Check-in", "Check-out"}, 0) {
        private static final long serialVersionUID = 1L;
        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(tableModel);

    private final JComboBox<String> cbEmp = new JComboBox<>();
    private final JTextField tfDate = new JTextField(10);
    private final JComboBox<String> cbStatus = new JComboBox<>(new String[]{"Present", "Absent", "Late", "On Leave"});
    private final JTextField tfCheckin = new JTextField(6);
    private final JTextField tfCheckout = new JTextField(6);

    private final JComboBox<String> cbMonth = new JComboBox<>();
    private final JComboBox<Integer> cbYear = new JComboBox<>();
    private final JTextField tfFilterEmp = new JTextField(10);

    // Salary statistics labels
    private final JLabel lblTotalSalary = new JLabel("₱0.00");
    private final JLabel lblTotalDays = new JLabel("0");
    private final JLabel lblPresentDays = new JLabel("0");
    private final JLabel lblAbsentDays = new JLabel("0");

    public Attendance() {
        super("Attendance Manager");
        
        // Apply modern look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1200, 720);
        setLocationRelativeTo(null);
        
        initDb();
        initModernUI();
        loadEmployees();
        initMonthYearSelectors();

        if (isAttendanceTableEmpty() && Files.exists(ATT_CSV)) {
            importCsvSilent(ATT_CSV);
        }
        refreshTable();

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) { 
                saveAttendanceToCsv(ATT_CSV); 
            }
        });
    }

    private void initDb() {
        String sql = "CREATE TABLE IF NOT EXISTS attendance ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "emp_id TEXT NOT NULL,"
                + "date TEXT NOT NULL,"
                + "status TEXT,"
                + "checkin TEXT,"
                + "checkout TEXT,"
                + "UNIQUE(emp_id, date) ON CONFLICT ABORT"
                + ");";
        try (Connection c = DriverManager.getConnection(DB_URL); Statement s = c.createStatement()) {
            s.execute(sql);
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Unable to initialize attendance DB: " + e.getMessage(), 
                "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void initModernUI() {
        getContentPane().setBackground(BG_LIGHT);
        setLayout(new BorderLayout(15, 15));

        // Header panel
        JPanel header = createHeaderPanel();
        add(header, BorderLayout.NORTH);

        // Main content
        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setBackground(BG_LIGHT);
        center.setBorder(new EmptyBorder(0, 15, 15, 15));

        // Table panel
        JPanel tablePanel = createModernTablePanel();
        center.add(tablePanel, BorderLayout.CENTER);

        add(center, BorderLayout.CENTER);

        // Right sidebar (scrollable)
        JPanel sidebar = createSidebarPanel();

        // Wrap sidebar in scroll pane
        JScrollPane scrollSidebar = new JScrollPane(sidebar);
        scrollSidebar.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollSidebar.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollSidebar.setBorder(BorderFactory.createEmptyBorder());
        scrollSidebar.getViewport().setBackground(BG_LIGHT);
        
        add(scrollSidebar, BorderLayout.EAST);
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel();
        header.setLayout(new BorderLayout(15, 15));
        header.setBackground(BG_WHITE);
        header.setBorder(new EmptyBorder(15, 15, 15, 15));
        
        // Title
        JLabel title = new JLabel("Attendance Management");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(TEXT_DARK);
        header.add(title, BorderLayout.WEST);
        
        // Form panel
        JPanel formPanel = createModernFormPanel();
        header.add(formPanel, BorderLayout.CENTER);
        
        return header;
    }

    private JPanel createModernFormPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new GridBagLayout());
        panel.setBackground(BG_WHITE);
        
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 8, 5, 8);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        // Row 1
        c.gridx = 0; c.gridy = 0; c.weightx = 0;
        panel.add(createLabel("Employee:"), c);
        c.gridx = 1; c.weightx = 1;
        styleComboBox(cbEmp);
        cbEmp.setPreferredSize(new Dimension(180, 32));
        panel.add(cbEmp, c);

        c.gridx = 2; c.weightx = 0;
        panel.add(createLabel("Date:"), c);
        c.gridx = 3; c.weightx = 0.5;
        styleTextField(tfDate);
        tfDate.setPreferredSize(new Dimension(120, 32));
        tfDate.setText(LocalDate.now().format(DateTimeFormatter.ISO_DATE));
        panel.add(tfDate, c);

        c.gridx = 4; c.weightx = 0;
        panel.add(createLabel("Status:"), c);
        c.gridx = 5; c.weightx = 0.7;
        styleComboBox(cbStatus);
        cbStatus.setPreferredSize(new Dimension(120, 32));
        panel.add(cbStatus, c);

        // Row 2
        c.gridx = 0; c.gridy = 1; c.weightx = 0;
        panel.add(createLabel("Check-in:"), c);
        c.gridx = 1; c.weightx = 0.5;
        styleTextField(tfCheckin);
        tfCheckin.setPreferredSize(new Dimension(90, 32));
        panel.add(tfCheckin, c);

        c.gridx = 2; c.weightx = 0;
        panel.add(createLabel("Check-out:"), c);
        c.gridx = 3; c.weightx = 0.5;
        styleTextField(tfCheckout);
        tfCheckout.setPreferredSize(new Dimension(90, 32));
        panel.add(tfCheckout, c);

        // Buttons
        c.gridx = 4; c.gridy = 1; c.gridwidth = 2; c.weightx = 1;
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnPanel.setBackground(BG_WHITE);
        
        JButton btnAdd = createModernButton("Add", PRIMARY, true);
        JButton btnUpdate = createModernButton("Update", ACCENT, true);
        JButton btnDelete = createModernButton("Delete", DANGER, true);
        JButton btnClear = createModernButton("Clear", TEXT_LIGHT, false);
        
        btnPanel.add(btnAdd);
        btnPanel.add(btnUpdate);
        btnPanel.add(btnDelete);
        btnPanel.add(btnClear);
        panel.add(btnPanel, c);

        // Event handlers
        btnAdd.addActionListener(e -> { addRecord(); saveAttendanceToCsv(ATT_CSV); });
        btnUpdate.addActionListener(e -> { updateRecord(); saveAttendanceToCsv(ATT_CSV); });
        btnDelete.addActionListener(e -> { deleteRecord(); saveAttendanceToCsv(ATT_CSV); });
        btnClear.addActionListener(e -> clearForm());

        return panel;
    }

    private JPanel createModernTablePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(BG_WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 220, 220), 1),
            new EmptyBorder(15, 15, 15, 15)
        ));

        // Table styling
        table.setRowSorter(sorter);
        table.setFillsViewportHeight(true);
        table.setRowHeight(38);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setGridColor(new Color(230, 230, 230));
        table.setSelectionBackground(new Color(41, 128, 185, 50));
        table.setSelectionForeground(TEXT_DARK);
        table.setShowVerticalLines(true);
        table.setIntercellSpacing(new Dimension(1, 1));

        // Header styling
        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setBackground(PRIMARY);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(header.getWidth(), 42));
        header.setBorder(BorderFactory.createEmptyBorder());

        // Status column renderer with color coding
        table.getColumnModel().getColumn(3).setCellRenderer(new StatusCellRenderer());
        
        // Center align ID column
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        panel.add(scroll, BorderLayout.CENTER);

        // Selection listener
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int sel = table.getSelectedRow();
                if (sel >= 0) {
                    int modelRow = table.convertRowIndexToModel(sel);
                    tfDate.setText(String.valueOf(tableModel.getValueAt(modelRow, 2)));
                    cbEmp.setSelectedItem(String.valueOf(tableModel.getValueAt(modelRow, 1)));
                    cbStatus.setSelectedItem(String.valueOf(tableModel.getValueAt(modelRow, 3)));
                    tfCheckin.setText(String.valueOf(tableModel.getValueAt(modelRow, 4)));
                    tfCheckout.setText(String.valueOf(tableModel.getValueAt(modelRow, 5)));
                }
            }
        });

        return panel;
    }

    private JPanel createSidebarPanel() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(BG_LIGHT);
        sidebar.setBorder(new EmptyBorder(0, 0, 15, 15));

        // Filter panel
        JPanel filterPanel = createFilterPanel();
        sidebar.add(filterPanel);
        sidebar.add(Box.createVerticalStrut(15));

        // Statistics panel
        JPanel statsPanel = createStatisticsPanel();
        sidebar.add(statsPanel);
        sidebar.add(Box.createVerticalStrut(15));

        // Actions panel
        JPanel actionsPanel = createActionsPanel();
        sidebar.add(actionsPanel);

        // Glue to push everything to top if sidebar is taller than viewport
        sidebar.add(Box.createVerticalGlue());

        return sidebar;
    }


    private JPanel createFilterPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(BG_WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 220, 220), 1),
            new EmptyBorder(15, 15, 15, 15)
        ));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 250));

        JLabel title = new JLabel("Filters");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(TEXT_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(title);
        panel.add(Box.createVerticalStrut(12));

        // Month filter
        panel.add(createLabel("Month:"));
        panel.add(Box.createVerticalStrut(5));
        styleComboBox(cbMonth);
        cbMonth.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        panel.add(cbMonth);
        panel.add(Box.createVerticalStrut(10));

        // Year filter
        panel.add(createLabel("Year:"));
        panel.add(Box.createVerticalStrut(5));
        styleComboBox(cbYear);
        cbYear.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        panel.add(cbYear);
        panel.add(Box.createVerticalStrut(10));

        // Employee filter
        panel.add(createLabel("Filter by Employee ID:"));
        panel.add(Box.createVerticalStrut(5));
        styleTextField(tfFilterEmp);
        tfFilterEmp.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        panel.add(tfFilterEmp);
        panel.add(Box.createVerticalStrut(12));

        // Apply button
        JButton btnApply = createModernButton("Apply Filters", PRIMARY, true);
        btnApply.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnApply.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnApply.addActionListener(e -> refreshTable());
        panel.add(btnApply);

        return panel;
    }

    private JPanel createStatisticsPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(BG_WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 220, 220), 1),
            new EmptyBorder(15, 15, 15, 15)
        ));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 280));

        JLabel title = new JLabel("Monthly Statistics");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(TEXT_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(title);
        panel.add(Box.createVerticalStrut(15));

        // Total Salary Card
        panel.add(createStatCard("Total Salary", lblTotalSalary, ACCENT));
        panel.add(Box.createVerticalStrut(10));

        // Days cards
        panel.add(createStatCard("Total Days", lblTotalDays, PRIMARY));
        panel.add(Box.createVerticalStrut(10));
        
        panel.add(createStatCard("Present Days", lblPresentDays, new Color(46, 204, 113)));
        panel.add(Box.createVerticalStrut(10));
        
        panel.add(createStatCard("Absent Days", lblAbsentDays, DANGER));

        return panel;
    }

    private JPanel createStatCard(String label, JLabel valueLabel, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(10, 5));
        card.setBackground(new Color(accentColor.getRed(), accentColor.getGreen(), accentColor.getBlue(), 15));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(accentColor.getRed(), accentColor.getGreen(), accentColor.getBlue(), 50), 1),
            new EmptyBorder(10, 12, 10, 12)
        ));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setForeground(TEXT_DARK);
        card.add(lbl, BorderLayout.NORTH);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        valueLabel.setForeground(accentColor);
        card.add(valueLabel, BorderLayout.CENTER);

        return card;
    }

    private JPanel createActionsPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(BG_WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 220, 220), 1),
            new EmptyBorder(15, 15, 15, 15)
        ));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));

        JLabel title = new JLabel("Actions");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(TEXT_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(title);
        panel.add(Box.createVerticalStrut(12));

        JButton btnExport = createModernButton("Export CSV", PRIMARY, false);
        btnExport.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnExport.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnExport.addActionListener(e -> exportCsv());
        panel.add(btnExport);
        
        panel.add(Box.createVerticalStrut(8));

        JButton btnImport = createModernButton("Import CSV", PRIMARY, false);
        btnImport.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnImport.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnImport.addActionListener(e -> { importCsv(); refreshTable(); saveAttendanceToCsv(ATT_CSV); });
        panel.add(btnImport);

        return panel;
    }

    private JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        label.setForeground(TEXT_DARK);
        return label;
    }

    private JButton createModernButton(String text, Color bgColor, boolean isPrimary) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(isPrimary ? Color.BLACK : bgColor);
        btn.setBackground(isPrimary ? bgColor : Color.BLACK);
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(bgColor, isPrimary ? 0 : 2),
            new EmptyBorder(8, 16, 8, 16)
        ));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                if (isPrimary) {
                    btn.setBackground(bgColor.darker());
                } else {
                    btn.setBackground(new Color(bgColor.getRed(), bgColor.getGreen(), bgColor.getBlue(), 20));
                }
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn.setBackground(isPrimary ? bgColor : Color.WHITE);
            }
        });
        
        return btn;
    }

    private void styleTextField(JTextField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 220, 220), 1),
            new EmptyBorder(5, 10, 5, 10)
        ));
    }

    private void styleComboBox(JComboBox<?> combo) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        combo.setBackground(Color.WHITE);
        combo.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 220, 220), 1),
            new EmptyBorder(2, 5, 2, 5)
        ));
    }

    // Status cell renderer with color coding
    private static class StatusCellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, 
                boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            
            if (!isSelected) {
                String status = String.valueOf(value);
                switch (status) {
                    case "Present":
                        c.setForeground(new Color(46, 204, 113));
                        break;
                    case "Absent":
                        c.setForeground(new Color(231, 76, 60));
                        break;
                    case "Late":
                        c.setForeground(new Color(241, 196, 15));
                        break;
                    case "On Leave":
                        c.setForeground(new Color(52, 152, 219));
                        break;
                    default:
                        c.setForeground(TEXT_DARK);
                }
                setFont(getFont().deriveFont(Font.BOLD));
            }
            
            setHorizontalAlignment(SwingConstants.CENTER);
            return c;
        }
    }

    private void initMonthYearSelectors() {
        cbMonth.removeAllItems();
        String[] months = new java.text.DateFormatSymbols().getMonths();
        for (int i = 0; i < 12; i++) {
            cbMonth.addItem(String.format("%02d - %s", i+1, months[i]));
        }
        int currentYear = LocalDate.now().getYear();
        for (int y = currentYear - 5; y <= currentYear + 1; y++) {
            cbYear.addItem(y);
        }
        cbMonth.setSelectedIndex(LocalDate.now().getMonthValue() - 1);
        cbYear.setSelectedItem(currentYear);
    }

    private void loadEmployees() {
        List<String> empIds = new ArrayList<>();
        if (Files.exists(EMP_CSV)) {
            try (BufferedReader br = Files.newBufferedReader(EMP_CSV)) {
                String header = br.readLine();
                String line;
                while ((line = br.readLine()) != null) {
                    String[] parts = parseCsvLineInternal(line);
                    if (parts.length > 0 && parts[0] != null && !parts[0].isBlank()) {
                        empIds.add(parts[0]);
                    }
                }
            } catch (IOException ignored) {}
        }
        if (empIds.isEmpty()) {
            try (Connection c = DriverManager.getConnection(DB_URL); 
                 PreparedStatement ps = c.prepareStatement("SELECT id FROM employees ORDER BY id"); 
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) empIds.add(rs.getString("id"));
            } catch (SQLException ignored) {}
        }
        cbEmp.removeAllItems();
        for (String id : empIds) cbEmp.addItem(id);
    }

    private Map<String, Double> loadEmployeeSalaries() {
        Map<String, Double> salaries = new HashMap<>();
        if (Files.exists(EMP_CSV)) {
            try (BufferedReader br = Files.newBufferedReader(EMP_CSV)) {
                String header = br.readLine();
                String line;
                while ((line = br.readLine()) != null) {
                    String[] parts = parseCsvLineInternal(line);
                    if (parts.length >= 5) {
                        String empId = parts[0].trim();
                        try {
                            double salary = Double.parseDouble(parts[4].trim());
                            salaries.put(empId, salary);
                        } catch (NumberFormatException ignored) {}
                    }
                }
            } catch (IOException ignored) {}
        }
        return salaries;
    }

    private void calculateMonthlySalary() {
        Map<String, Double> empSalaries = loadEmployeeSalaries();
        Map<String, Integer> presentDaysMap = new HashMap<>();
        int totalDays = 0;
        int presentDays = 0;
        int absentDays = 0;

        // Count attendance days for each employee
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            String empId = String.valueOf(tableModel.getValueAt(i, 1));
            String status = String.valueOf(tableModel.getValueAt(i, 3));
            
            totalDays++;
            
            if ("Present".equals(status) || "Late".equals(status)) {
                presentDays++;
                presentDaysMap.put(empId, presentDaysMap.getOrDefault(empId, 0) + 1);
            } else if ("Absent".equals(status)) {
                absentDays++;
            }
        }

        // Calculate total salary based on daily rate
        double totalSalary = 0.0;
        DecimalFormat df = new DecimalFormat("#,##0.00");
        
        for (Map.Entry<String, Integer> entry : presentDaysMap.entrySet()) {
            String empId = entry.getKey();
            int days = entry.getValue();
            
            if (empSalaries.containsKey(empId)) {
                double monthlySalary = empSalaries.get(empId);
                // Assuming 22 working days per month
                double dailyRate = monthlySalary / 22.0;
                totalSalary += dailyRate * days;
            }
        }

        // Update labels
        lblTotalSalary.setText("P" + df.format(totalSalary));
        lblTotalDays.setText(String.valueOf(totalDays));
        lblPresentDays.setText(String.valueOf(presentDays));
        lblAbsentDays.setText(String.valueOf(absentDays));
    }

    private String[] parseCsvLineInternal(String line) {
        List<String> parts = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                parts.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(ch);
            }
        }
        parts.add(cur.toString());
        return parts.toArray(new String[0]);
    }

    private boolean isAttendanceTableEmpty() {
        String sql = "SELECT 1 FROM attendance LIMIT 1";
        try (Connection c = DriverManager.getConnection(DB_URL); 
             PreparedStatement ps = c.prepareStatement(sql); 
             ResultSet rs = ps.executeQuery()) {
            return !rs.next();
        } catch (SQLException e) {
            return true;
        }
    }

    private void addRecord() {
        String emp = (String) cbEmp.getSelectedItem();
        String date = tfDate.getText().trim();
        String status = (String) cbStatus.getSelectedItem();
        String ci = tfCheckin.getText().trim();
        String co = tfCheckout.getText().trim();

        if ((emp == null || emp.isBlank()) && date.isBlank() && 
            (status == null || status.isBlank()) && ci.isBlank() && co.isBlank()) {
            JOptionPane.showMessageDialog(this, "All fields are empty. Cannot add record.", 
                "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (emp == null || emp.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select an employee.", 
                "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!isValidDate(date)) {
            JOptionPane.showMessageDialog(this, "Date must be YYYY-MM-DD.", 
                "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (ci.isEmpty() || co.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Both Check-in and Check-out must be filled before proceeding.", 
                "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String findSql = "SELECT id FROM attendance WHERE emp_id=? AND date=?";
        try (Connection c = DriverManager.getConnection(DB_URL); 
             PreparedStatement findPs = c.prepareStatement(findSql)) {
            findPs.setString(1, emp);
            findPs.setString(2, date);
            try (ResultSet rs = findPs.executeQuery()) {
                if (rs.next()) {
                    int existingId = rs.getInt("id");
                    int opt = JOptionPane.showConfirmDialog(this, 
                        "An attendance record for employee '" + emp + "' on " + date + 
                        " already exists (ID=" + existingId + ").\nDo you want to overwrite it?", 
                        "Record Exists", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                    if (opt == JOptionPane.YES_OPTION) {
                        String upd = "UPDATE attendance SET status=?, checkin=?, checkout=? WHERE id=?";
                        try (PreparedStatement ups = c.prepareStatement(upd)) {
                            ups.setString(1, status);
                            ups.setString(2, ci);
                            ups.setString(3, co);
                            ups.setInt(4, existingId);
                            ups.executeUpdate();
                        }
                        refreshTable();
                        clearForm();
                        return;
                    } else {
                        return;
                    }
                }
            }
            String ins = "INSERT INTO attendance(emp_id,date,status,checkin,checkout) VALUES (?,?,?,?,?)";
            try (PreparedStatement ps = c.prepareStatement(ins)) {
                ps.setString(1, emp);
                ps.setString(2, date);
                ps.setString(3, status);
                ps.setString(4, ci);
                ps.setString(5, co);
                ps.executeUpdate();
                refreshTable();
                clearForm();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Unable to add: " + e.getMessage());
        }
    }

    private void updateRecord() {
        int sel = table.getSelectedRow();
        if (sel < 0) {
            JOptionPane.showMessageDialog(this, "Select a row to update.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(sel);
        String id = String.valueOf(tableModel.getValueAt(modelRow, 0));
        String emp = (String) cbEmp.getSelectedItem();
        String date = tfDate.getText().trim();
        String status = (String) cbStatus.getSelectedItem();
        String ci = tfCheckin.getText().trim();
        String co = tfCheckout.getText().trim();

        if (!isValidDate(date)) {
            JOptionPane.showMessageDialog(this, "Date must be YYYY-MM-DD.");
            return;
        }

        if (ci.isEmpty() || co.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Both Check-in and Check-out must be filled before updating.", 
                "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try (Connection c = DriverManager.getConnection(DB_URL); 
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE attendance SET emp_id=?,date=?,status=?,checkin=?,checkout=? WHERE id=?")) {
            ps.setString(1, emp);
            ps.setString(2, date);
            ps.setString(3, status);
            ps.setString(4, ci);
            ps.setString(5, co);
            ps.setInt(6, Integer.parseInt(id));
            ps.executeUpdate();
            refreshTable();
            clearForm();
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Unable to update: " + e.getMessage());
        }
    }

    private void deleteRecord() {
        int sel = table.getSelectedRow();
        if (sel < 0) {
            JOptionPane.showMessageDialog(this, "Select a row to delete.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(sel);
        String id = String.valueOf(tableModel.getValueAt(modelRow, 0));
        int conf = JOptionPane.showConfirmDialog(this, 
            "Delete attendance record " + id + "?", 
            "Confirm", JOptionPane.YES_NO_OPTION);
        if (conf == JOptionPane.YES_OPTION) {
            try (Connection c = DriverManager.getConnection(DB_URL); 
                 PreparedStatement ps = c.prepareStatement("DELETE FROM attendance WHERE id=?")) {
                ps.setInt(1, Integer.parseInt(id));
                ps.executeUpdate();
                refreshTable();
                clearForm();
            } catch (SQLException e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(this, "Unable to delete: " + e.getMessage());
            }
        }
    }

    private void clearForm() {
        tfDate.setText(LocalDate.now().format(DateTimeFormatter.ISO_DATE));
        tfCheckin.setText("");
        tfCheckout.setText("");
        cbStatus.setSelectedIndex(0);
        table.clearSelection();
    }

    private boolean isValidDate(String d) {
        try {
            LocalDate.parse(d, DateTimeFormatter.ISO_DATE);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        int monthIndex = cbMonth.getSelectedIndex() + 1;
        int year = (Integer) cbYear.getSelectedItem();
        String sql = "SELECT id, emp_id, date, status, checkin, checkout FROM attendance " +
                     "WHERE strftime('%Y',date)=? AND strftime('%m',date)=? " +
                     "ORDER BY date ASC, id ASC";
        try (Connection c = DriverManager.getConnection(DB_URL); 
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, String.valueOf(year));
            ps.setString(2, String.format("%02d", monthIndex));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Vector<Object> row = new Vector<>();
                    row.add(rs.getInt("id"));
                    row.add(rs.getString("emp_id"));
                    row.add(rs.getString("date"));
                    row.add(rs.getString("status"));
                    row.add(rs.getString("checkin"));
                    row.add(rs.getString("checkout"));
                    tableModel.addRow(row);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        String empFilter = tfFilterEmp.getText().trim();
        if (!empFilter.isEmpty()) {
            for (int i = tableModel.getRowCount() - 1; i >= 0; i--) {
                String re = String.valueOf(tableModel.getValueAt(i, 1));
                if (!re.contains(empFilter)) {
                    tableModel.removeRow(i);
                }
            }
        }
        
        // Calculate monthly salary after refreshing table
        calculateMonthlySalary();
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export attendance CSV");
        int res = chooser.showSaveDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            Path out = chooser.getSelectedFile().toPath();
            saveAttendanceToCsv(out);
            JOptionPane.showMessageDialog(this, "Exported to " + out.toAbsolutePath());
        }
    }

    private void importCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Import attendance CSV");
        int res = chooser.showOpenDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            Path in = chooser.getSelectedFile().toPath();
            importCsvSilent(in);
            refreshTable();
            saveAttendanceToCsv(ATT_CSV);
            JOptionPane.showMessageDialog(this, "Imported from " + in.toAbsolutePath());
        }
    }

    private void importCsvSilent(Path in) {
        if (!Files.exists(in)) return;
        try (BufferedReader br = Files.newBufferedReader(in); 
             Connection c = DriverManager.getConnection(DB_URL)) {
            String header = br.readLine();
            String line;
            String sql = "INSERT OR REPLACE INTO attendance(id,emp_id,date,status,checkin,checkout) VALUES (?,?,?,?,?,?)";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                while ((line = br.readLine()) != null) {
                    String[] parts = parseCsvLineInternal(line);
                    if (parts.length < 6) continue;
                    try {
                        ps.setInt(1, Integer.parseInt(parts[0]));
                    } catch (NumberFormatException ex) {
                        ps.setNull(1, Types.INTEGER);
                    }
                    ps.setString(2, unquote(parts[1]));
                    ps.setString(3, unquote(parts[2]));
                    ps.setString(4, unquote(parts[3]));
                    ps.setString(5, unquote(parts[4]));
                    ps.setString(6, unquote(parts[5]));
                    ps.executeUpdate();
                }
            }
            saveAttendanceToCsv(ATT_CSV);
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error importing CSV: " + e.getMessage());
        }
    }

    private String unquote(String s) {
        if (s == null) return "";
        s = s.trim();
        if (s.startsWith("\"") && s.endsWith("\"")) {
            return s.substring(1, s.length() - 1).replace("\"\"", "\"");
        }
        return s;
    }

    private void saveAttendanceToCsv(Path out) {
        try (BufferedWriter bw = Files.newBufferedWriter(out)) {
            bw.write("id,emp_id,date,status,checkin,checkout\n");
            String sql = "SELECT id, emp_id, date, status, checkin, checkout FROM attendance " +
                        "ORDER BY date ASC, id ASC";
            try (Connection c = DriverManager.getConnection(DB_URL);
                 PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    StringJoiner sj = new StringJoiner(",");
                    sj.add(String.valueOf(rs.getInt("id")));
                    sj.add(quote(rs.getString("emp_id")));
                    sj.add(quote(rs.getString("date")));
                    sj.add(quote(rs.getString("status")));
                    sj.add(quote(rs.getString("checkin")));
                    sj.add(quote(rs.getString("checkout")));
                    bw.write(sj.toString());
                    bw.newLine();
                }
            }
        } catch (IOException | SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error saving CSV: " + e.getMessage());
        }
    }

    private String quote(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Attendance().setVisible(true));
    }
}
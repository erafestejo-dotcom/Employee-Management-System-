	package employeeManagement;
	
	import javax.swing.*;
	import javax.swing.border.EmptyBorder;
	import java.awt.*;
	import java.awt.geom.RoundRectangle2D;
	import java.io.*;
	import java.nio.file.*;
	
	public class LoginPage extends JFrame {
	
	    private static final String ADMIN_CSV = "admins.csv";
	
	    private RoundedTextField tfUser = new RoundedTextField(15);
	    private RoundedPasswordField tfPass = new RoundedPasswordField(15);
	
	    public LoginPage() {
	        setTitle("Login - Employee Management System");
	        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
	        setSize(430, 380);
	        setLocationRelativeTo(null);
	        setResizable(false);
	
	        ensureAdminCsvExists();
	
	        // ------- Background Panel -------
	        JPanel background = new JPanel(new GridBagLayout());
	        background.setBackground(new Color(245, 247, 250));
	
	        // ------- Card (centered white box) -------
	        JPanel card = new JPanel();
	        card.setPreferredSize(new Dimension(360, 280));
	        card.setBackground(Color.WHITE);
	        card.setBorder(new EmptyBorder(20, 20, 20, 20));
	        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
	
	        // Title
	        JLabel title = new JLabel("Employee Management System", SwingConstants.CENTER);
	        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
	        title.setAlignmentX(Component.CENTER_ALIGNMENT);
	        title.setBorder(new EmptyBorder(0, 0, 15, 0));
	
	        // Username Label
	        JLabel lblU = new JLabel("Username");
	        lblU.setFont(new Font("Segoe UI", Font.PLAIN, 14));
	        lblU.setAlignmentX(Component.CENTER_ALIGNMENT);
	
	        tfUser.setMaximumSize(new Dimension(300, 38));
	
	        // Password Label
	        JLabel lblP = new JLabel("Password");
	        lblP.setFont(new Font("Segoe UI", Font.PLAIN, 14));
	        lblP.setAlignmentX(Component.CENTER_ALIGNMENT);
	
	        tfPass.setMaximumSize(new Dimension(300, 38));
	
	        // Login Button (rounded)
	        RoundedButton btnLogin = new RoundedButton("Login", 20);
	        btnLogin.setFont(new Font("Segoe UI", Font.BOLD, 15));
	        btnLogin.setBackground(new Color(33, 150, 243));
	        btnLogin.setForeground(Color.WHITE);
	        btnLogin.setAlignmentX(Component.CENTER_ALIGNMENT);
	
	        btnLogin.addActionListener(_ -> onLogin());
	
	        // Exit Button (rounded)
	        RoundedButton btnExit = new RoundedButton("Exit", 20);
	        btnExit.setFont(new Font("Segoe UI", Font.PLAIN, 14));
	        btnExit.setBackground(new Color(230, 230, 230));
	        btnExit.setForeground(Color.BLACK);
	        btnExit.setAlignmentX(Component.CENTER_ALIGNMENT);
	        btnExit.addActionListener(_ -> System.exit(0));
	
	        // Spacing + Add elements to card
	        card.add(title);
	        card.add(lblU);
	        card.add(tfUser);
	        card.add(Box.createVerticalStrut(5));
	        card.add(lblP);
	        card.add(tfPass);
	        card.add(Box.createVerticalStrut(10));
	        card.add(btnLogin);
	        card.add(Box.createVerticalStrut(10));
	        card.add(btnExit);
	
	        background.add(card);
	        add(background);
	
	        setVisible(true);
	    }
	
	    // ==========================================================
	    // CSV Handling
	    // ==========================================================
	    private void ensureAdminCsvExists() {
	        Path p = Paths.get(ADMIN_CSV);
	        if (!Files.exists(p)) {
	            try (BufferedWriter bw = Files.newBufferedWriter(p)) {
	                bw.write("username,password");
	                bw.newLine();
	                bw.write("admin,admin123");
	            } catch (IOException e) {
	                JOptionPane.showMessageDialog(this, "Error creating admin CSV.");
	            }
	        }
	    }
	
	    private boolean validateLogin(String user, String pass) {
	        try (BufferedReader br = Files.newBufferedReader(Paths.get(ADMIN_CSV))) {
	            br.readLine(); // skip header
	            String line;
	            while ((line = br.readLine()) != null) {
	                String[] p = line.split(",");
	                if (p.length >= 2 && user.equals(p[0]) && pass.equals(p[1])) {
	                    return true;
	                }
	            }
	        } catch (IOException e) {
	            JOptionPane.showMessageDialog(this, "Unable to read admin file.");
	        }
	        return false;
	    }
	
	    private void onLogin() {
	        String user = tfUser.getText().trim();
	        String pass = new String(tfPass.getPassword());
	
	        if (user.isEmpty() || pass.isEmpty()) {
	            JOptionPane.showMessageDialog(this, "Please enter username & password.");
	            return;
	        }
	
	        if (validateLogin(user, pass)) {
	            JOptionPane.showMessageDialog(this, "Login successful!");
	
	            SwingUtilities.invokeLater(() -> new EmployeeManagementSystem().setVisible(true));
	            dispose();
	        } else {
	            JOptionPane.showMessageDialog(this, "Invalid login!", "Error", JOptionPane.ERROR_MESSAGE);
	        }
	    }
	
	    public static void main(String[] args) {
	        new LoginPage();
	    }
	}
	
	
	// ========================================================================
	// Custom Rounded TextField
	// ========================================================================
	class RoundedTextField extends JTextField {
	    private int radius = 15;
	
	    public RoundedTextField(int size) {
	        super(size);
	        setOpaque(false);
	        setBorder(new EmptyBorder(8, 10, 8, 10));
	    }
	
	    @Override
	    protected void paintComponent(Graphics g) {
	        Graphics2D g2 = (Graphics2D) g.create();
	        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
	
	        g2.setColor(Color.WHITE);
	        g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
	
	        g2.setColor(new Color(180, 180, 180));
	        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
	
	        g2.dispose();
	        super.paintComponent(g);
	    }
	}
	
	
	// ========================================================================
	// Custom Rounded PasswordField
	// ========================================================================
	class RoundedPasswordField extends JPasswordField {
	    private int radius = 15;
	
	    public RoundedPasswordField(int size) {
	        super(size);
	        setOpaque(false);
	        setBorder(new EmptyBorder(8, 10, 8, 10));
	    }
	
	    @Override
	    protected void paintComponent(Graphics g) {
	        Graphics2D g2 = (Graphics2D) g.create();
	        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
	
	        g2.setColor(Color.WHITE);
	        g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
	
	        g2.setColor(new Color(180, 180, 180));
	        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
	
	        g2.dispose();
	        super.paintComponent(g);
	    }
	}
	
	
	// ========================================================================
	// Custom Rounded Button
	// ========================================================================
	class RoundedButton extends JButton {
	    private int radius;
	
	    public RoundedButton(String text, int radius) {
	        super(text);
	        this.radius = radius;
	        setFocusPainted(false);
	        setContentAreaFilled(false);
	        setBorder(new EmptyBorder(10, 20, 10, 20));
	        setCursor(new Cursor(Cursor.HAND_CURSOR));
	    }
	
	    @Override
	    protected void paintComponent(Graphics g) {
	        Graphics2D g2 = (Graphics2D) g.create();
	        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
	
	        g2.setColor(getBackground());
	        g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
	
	        super.paintComponent(g);
	        g2.dispose();
	    }
	
	    @Override
	    public void paintBorder(Graphics g) {
	        // No border for modern look
	    }
	}


import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.Vector;

public class BusApp  extends JFrame {
    // ---- CHANGE THIS to your MySQL root password ----
    private static final String DB_PASSWORD = "#$aksvrOuo.1";
    // ------------------------------------------------

    private static final String DB_URL = "jdbc:mysql://localhost:3306/travel_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private Connection conn;

    private CardLayout cards;
    private JPanel cardPanel;

    // Shared components
    private int loggedUserId = -1;
    private String loggedUserName = null;
    private String loggedUserEmail = null;
    private String loggedUserType = "customer";

    // UI components used across pages
    private JLabel statusLabel = new JLabel("Not logged in");
    private JTable routesTable;
    private DefaultTableModel routesModel;

    public BusApp() {
        setTitle("Travel & Transport Reservation System");
        setSize(820, 560);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // Connect DB and ensure schema
        connectAndInitDB();

        // Layout: top status + center cards + bottom
        setLayout(new BorderLayout(8, 8));
        add(buildTopPanel(), BorderLayout.NORTH);
        cardPanel = new JPanel();
        cards = new CardLayout();
        cardPanel.setLayout(cards);

        // create pages
        cardPanel.add(buildHomePanel(), "home");
        cardPanel.add(buildRegisterPanel(), "register");
        cardPanel.add(buildLoginPanel(), "login");
        cardPanel.add(buildRoutesPanel(), "routes");
        cardPanel.add(buildBookingPanel(), "booking");
        cardPanel.add(buildFeedbackPanel(), "feedback");
        cardPanel.add(buildAdminPanel(), "admin");

        add(cardPanel, BorderLayout.CENTER);
        add(buildBottomPanel(), BorderLayout.SOUTH);

        // show home
        cards.show(cardPanel, "home");
    }

    // ---------------- DB ----------------
    private void connectAndInitDB() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            // Connect to MySQL (initially without database to create it if necessary)
            Connection temp = DriverManager.getConnection("jdbc:mysql://localhost:3306/?useSSL=false&serverTimezone=UTC", "root", DB_PASSWORD);
            Statement st = temp.createStatement();
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS travel_db");
            temp.close();

            conn = DriverManager.getConnection(DB_URL, "root", DB_PASSWORD);
            // Create tables if not exist
            String users = "CREATE TABLE IF NOT EXISTS users (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY," +
                    "name VARCHAR(100) NOT NULL," +
                    "email VARCHAR(150) UNIQUE NOT NULL," +
                    "password VARCHAR(100) NOT NULL," +
                    "user_type VARCHAR(20) DEFAULT 'customer'" +
                    ")";
            String routes = "CREATE TABLE IF NOT EXISTS routes (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY," +
                    "source VARCHAR(100) NOT NULL," +
                    "destination VARCHAR(100) NOT NULL," +
                    "departure_time VARCHAR(50)," +
                    "fare DECIMAL(10,2) NOT NULL" +
                    ")";
            String bookings = "CREATE TABLE IF NOT EXISTS bookings (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY," +
                    "user_id INT NOT NULL," +
                    "route_id INT NOT NULL," +
                    "seats INT NOT NULL," +
                    "total_fare DECIMAL(10,2) NOT NULL," +
                    "booking_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                    "FOREIGN KEY (route_id) REFERENCES routes(id) ON DELETE CASCADE" +
                    ")";
            String feedback = "CREATE TABLE IF NOT EXISTS feedback (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY," +
                    "user_id INT NOT NULL," +
                    "route_id INT NOT NULL," +
                    "rating INT," +
                    "comments VARCHAR(255)," +
                    "submitted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                    "FOREIGN KEY (route_id) REFERENCES routes(id) ON DELETE CASCADE" +
                    ")";

            Statement s = conn.createStatement();
            s.executeUpdate(users);
            s.executeUpdate(routes);
            s.executeUpdate(bookings);
            s.executeUpdate(feedback);

            // Insert default admin if not exists
            PreparedStatement ps = conn.prepareStatement("SELECT id FROM users WHERE email = ?");
            ps.setString(1, "admin@travel.com");
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                PreparedStatement ins = conn.prepareStatement("INSERT INTO users(name,email,password,user_type) VALUES(?,?,?,?)");
                ins.setString(1, "Admin");
                ins.setString(2, "admin@travel.com");
                ins.setString(3, "admin123"); // demo password
                ins.setString(4, "admin");
                ins.executeUpdate();
                ins.close();
            }
            ps.close();

            // If routes empty, insert sample routes
            Statement rs2 = conn.createStatement();
            ResultSet rcount = rs2.executeQuery("SELECT COUNT(*) FROM routes");
            if (rcount.next() && rcount.getInt(1) == 0) {
                PreparedStatement rins = conn.prepareStatement("INSERT INTO routes(source,destination,departure_time,fare) VALUES (?,?,?,?)");
                rins.setString(1, "Chennai");
                rins.setString(2, "Bangalore");
                rins.setString(3, "07:30 AM");
                rins.setDouble(4, 550.00);
                rins.executeUpdate();

                rins.setString(1, "Coimbatore");
                rins.setString(2, "Madurai");
                rins.setString(3, "09:00 AM");
                rins.setDouble(4, 300.00);
                rins.executeUpdate();

                rins.setString(1, "Trichy");
                rins.setString(2, "Chennai");
                rins.setString(3, "05:00 PM");
                rins.setDouble(4, 450.00);
                rins.executeUpdate();
                rins.close();
            }
            rcount.close();
            rs2.close();

            statusLabel.setText("DB connected");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "DB Init Error: " + ex.getMessage());
            statusLabel.setText("DB Error");
            ex.printStackTrace();
        }
    }

    // ---------------- UI Panels ----------------
    private JPanel buildTopPanel() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        JLabel title = new JLabel("Travel & Transport Reservation System", SwingConstants.LEFT);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        p.add(title, BorderLayout.WEST);

        statusLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        p.add(statusLabel, BorderLayout.EAST);
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        return p;
    }

    private JPanel buildBottomPanel() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton home = new JButton("Home");
        JButton routes = new JButton("Routes");
        JButton login = new JButton("Login");
        JButton admin = new JButton("Admin Dashboard");
        home.addActionListener(e -> cards.show(cardPanel, "home"));
        routes.addActionListener(e -> {
            refreshRoutesTable();
            cards.show(cardPanel, "routes");
        });
        login.addActionListener(e -> cards.show(cardPanel, "login"));
        admin.addActionListener(e -> {
            if ("admin".equalsIgnoreCase(loggedUserType)) {
                refreshAdminPanel();
                cards.show(cardPanel, "admin");
            } else {
                JOptionPane.showMessageDialog(this, "Admin only: please login as admin (admin@travel.com / admin123)");
            }
        });
        p.add(home);
        p.add(routes);
        p.add(login);
        p.add(admin);
        return p;
    }

    private JPanel buildHomePanel() {
        JPanel p = new JPanel(new BorderLayout());
        JLabel welcome = new JLabel("<html><center><h1 style='color:#2c3e50'>Welcome!</h1>" +
                "<p style='font-size:12px'>Book bus tickets easily. Student discount available.</p></center></html>", SwingConstants.CENTER);
        p.add(welcome, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout());
        JButton reg = new JButton("Create New Account");
        JButton view = new JButton("View Routes");
        reg.addActionListener(e -> cards.show(cardPanel, "register"));
        view.addActionListener(e -> {
            refreshRoutesTable();
            cards.show(cardPanel, "routes");
        });
        btns.add(reg);
        btns.add(view);
        p.add(btns, BorderLayout.SOUTH);
        return p;
    }

    // ---- Register page ----
    private JPanel buildRegisterPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 8, 8, 8);

        JLabel head = new JLabel("Create new account"); head.setFont(new Font("SansSerif", Font.BOLD, 16));
        c.gridx=0; c.gridy=0; c.gridwidth=2; p.add(head, c);

        c.gridwidth=1;
        c.gridy=1; c.gridx=0; p.add(new JLabel("Name:"), c);
        JTextField name = new JTextField(18); c.gridx=1; p.add(name, c);

        c.gridy=2; c.gridx=0; p.add(new JLabel("Email:"), c);
        JTextField email = new JTextField(18); c.gridx=1; p.add(email, c);

        c.gridy=3; c.gridx=0; p.add(new JLabel("Password:"), c);
        JPasswordField pwd = new JPasswordField(18); c.gridx=1; p.add(pwd, c);

        c.gridy=4; c.gridx=0; p.add(new JLabel("Are you student?"), c);
        String[] types = {"No (regular)","Yes (student)"};
        JComboBox<String> typeBox = new JComboBox<>(types); c.gridx=1; p.add(typeBox, c);

        JButton create = new JButton("Register");
        JButton back = new JButton("Back");
        c.gridy=5; c.gridx=0; p.add(back, c);
        c.gridx=1; p.add(create, c);

        create.addActionListener(e -> {
            String n = name.getText().trim();
            String em = email.getText().trim();
            String pass = new String(pwd.getPassword()).trim();
            String utype = typeBox.getSelectedIndex()==1 ? "student" : "customer";
            if (n.isEmpty() || em.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please fill all fields.");
                return;
            }
            try {
                PreparedStatement ps = conn.prepareStatement("INSERT INTO users(name,email,password,user_type) VALUES(?,?,?,?)");
                ps.setString(1, n); ps.setString(2, em); ps.setString(3, pass); ps.setString(4, utype);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Registration successful! You can login now.");
                name.setText(""); email.setText(""); pwd.setText("");
                cards.show(cardPanel, "login");
            } catch (SQLIntegrityConstraintViolationException ex) {
                JOptionPane.showMessageDialog(this, "Email already used. Try login.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
            }
        });

        back.addActionListener(e -> cards.show(cardPanel, "home"));
        return p;
    }

    // ---- Login page ----
    private JPanel buildLoginPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8,8,8,8);
        c.gridx=0; c.gridy=0; c.gridwidth=2;
        JLabel head = new JLabel("Login"); head.setFont(new Font("SansSerif", Font.BOLD, 16));
        p.add(head, c);
        c.gridwidth=1;
        c.gridy=1; c.gridx=0; p.add(new JLabel("Email:"), c);
        JTextField emField = new JTextField(20); c.gridx=1; p.add(emField, c);
        c.gridy=2; c.gridx=0; p.add(new JLabel("Password:"), c);
        JPasswordField passField = new JPasswordField(20); c.gridx=1; p.add(passField, c);

        JButton loginBtn = new JButton("Login");
        JButton back = new JButton("Back");
        c.gridy=3; c.gridx=0; p.add(back, c);
        c.gridx=1; p.add(loginBtn, c);

        loginBtn.addActionListener(e -> {
            String em = emField.getText().trim();
            String pw = new String(passField.getPassword()).trim();
            if (em.isEmpty() || pw.isEmpty()) { JOptionPane.showMessageDialog(this, "Enter both"); return; }
            try {
                PreparedStatement ps = conn.prepareStatement("SELECT id,name,user_type FROM users WHERE email=? AND password=?");
                ps.setString(1, em); ps.setString(2, pw);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    loggedUserId = rs.getInt("id");
                    loggedUserName = rs.getString("name");
                    loggedUserType = rs.getString("user_type");
                    loggedUserEmail = em;
                    statusLabel.setText("Logged in: " + loggedUserName + " (" + loggedUserType + ")");
                    JOptionPane.showMessageDialog(this, "Welcome, " + loggedUserName);
                    refreshRoutesTable();
                    cards.show(cardPanel, "routes");
                } else {
                    JOptionPane.showMessageDialog(this, "Invalid credentials");
                }
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage()); }
        });

        back.addActionListener(e -> cards.show(cardPanel, "home"));
        return p;
    }

    // ---- Routes page ----
    private JPanel buildRoutesPanel() {
        JPanel p = new JPanel(new BorderLayout(8,8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Available Routes"));
        p.add(top, BorderLayout.NORTH);

        // Table for routes
        routesModel = new DefaultTableModel(new Object[]{"ID","Source","Destination","Time","Fare","Avg Rating"}, 0) {
            public boolean isCellEditable(int r, int c){return false;}
        };
        routesTable = new JTable(routesModel);
        JScrollPane sp = new JScrollPane(routesTable);
        p.add(sp, BorderLayout.CENTER);

        JPanel right = new JPanel(new GridLayout(6,1,6,6));
        JButton refresh = new JButton("Refresh");
        JButton book = new JButton("Book Selected");
        JButton rate = new JButton("Rate Selected");
        JButton myBookings = new JButton("My Bookings");
        JButton back = new JButton("Back");
        right.add(refresh); right.add(book); right.add(rate); right.add(myBookings); right.add(new JLabel()); right.add(back);
        p.add(right, BorderLayout.EAST);

        refresh.addActionListener(e -> refreshRoutesTable());
        book.addActionListener(e -> {
            int row = routesTable.getSelectedRow();
            if (row == -1) { JOptionPane.showMessageDialog(this, "Select a route first"); return; }
            if (loggedUserId == -1) { JOptionPane.showMessageDialog(this, "Login to book"); return; }
            int routeId = (int) routesModel.getValueAt(row,0);
            showBookingDialog(routeId);
        });
        rate.addActionListener(e -> {
            int row = routesTable.getSelectedRow();
            if (row == -1) { JOptionPane.showMessageDialog(this, "Select a route first"); return; }
            if (loggedUserId == -1) { JOptionPane.showMessageDialog(this, "Login to rate"); return; }
            int routeId = (int) routesModel.getValueAt(row,0);
            showRatingDialog(routeId);
        });
        myBookings.addActionListener(e -> showMyBookings());
        back.addActionListener(e -> cards.show(cardPanel, "home"));

        return p;
    }

    private void refreshRoutesTable() {
        try {
            routesModel.setRowCount(0);
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM routes");
            while (rs.next()) {
                int id = rs.getInt("id");
                String src = rs.getString("source");
                String dst = rs.getString("destination");
                String time = rs.getString("departure_time");
                double fare = rs.getDouble("fare");

                // compute average rating
                PreparedStatement pr = conn.prepareStatement("SELECT AVG(rating) AS avgR FROM feedback WHERE route_id=?");
                pr.setInt(1, id);
                ResultSet rr = pr.executeQuery();
                double avg = 0;
                if (rr.next()) avg = rr.getDouble("avgR");
                routesModel.addRow(new Object[]{id, src, dst, time, fare, (avg>0?String.format("%.1f",avg):"—")});
                pr.close();
            }
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Error refreshing routes: " + ex.getMessage()); }
    }

    // ---- Booking dialog & logic ----
    private void showBookingDialog(int routeId) {
        try {
            PreparedStatement ps = conn.prepareStatement("SELECT source,destination,fare,departure_time FROM routes WHERE id=?");
            ps.setInt(1, routeId);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) { JOptionPane.showMessageDialog(this, "Route not found"); return; }
            String src = rs.getString("source");
            String dst = rs.getString("destination");
            String time = rs.getString("departure_time");
            double fare = rs.getDouble("fare");

            JTextField seatsField = new JTextField("1");
            Object[] form = {
                    "Route: " + src + " ➜ " + dst + " ("+time+")",
                    "Fare per seat: ₹" + fare,
                    "Number of seats:", seatsField
            };
            int opt = JOptionPane.showConfirmDialog(this, form, "Book Ticket", JOptionPane.OK_CANCEL_OPTION);
            if (opt == JOptionPane.OK_OPTION) {
                int seats = Integer.parseInt(seatsField.getText().trim());
                double total = fare * seats;
                // apply student discount
                PreparedStatement pu = conn.prepareStatement("SELECT user_type FROM users WHERE id=?");
                pu.setInt(1, loggedUserId);
                ResultSet ru = pu.executeQuery();
                String ut = "customer";
                if (ru.next()) ut = ru.getString("user_type");
                if ("student".equalsIgnoreCase(ut)) {
                    total = total * 0.8; // 20% off
                }
                // insert booking
                PreparedStatement bk = conn.prepareStatement("INSERT INTO bookings(user_id,route_id,seats,total_fare) VALUES(?,?,?,?)");
                bk.setInt(1, loggedUserId); bk.setInt(2, routeId); bk.setInt(3, seats); bk.setDouble(4, total);
                bk.executeUpdate();

                // Simulate email confirmation
                JOptionPane.showMessageDialog(this, String.format("Booking successful!\nTotal: ₹%.2f\nConfirmation sent to %s (simulated)", total, loggedUserEmail));

                // Optionally show admin notifications etc.
            }
        } catch (NumberFormatException nfe) {
            JOptionPane.showMessageDialog(this, "Please enter valid number of seats.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Booking error: " + ex.getMessage());
        }
    }

    private void showMyBookings() {
        if (loggedUserId == -1) { JOptionPane.showMessageDialog(this, "Please login"); return; }
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "SELECT b.id,r.source,r.destination,r.departure_time,b.seats,b.total_fare,b.booking_time " +
                            "FROM bookings b JOIN routes r ON b.route_id = r.id WHERE b.user_id = ? ORDER BY b.booking_time DESC");
            ps.setInt(1, loggedUserId);
            ResultSet rs = ps.executeQuery();
            StringBuilder sb = new StringBuilder();
            sb.append("Your Bookings:\n\n");
            while (rs.next()) {
                sb.append(String.format("Booking ID: %d\nRoute: %s ➜ %s (%s)\nSeats: %d | Total: ₹%.2f\nTime: %s\n\n",
                        rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getInt(5), rs.getDouble(6), rs.getString(7)));
            }
            JTextArea ta = new JTextArea(sb.toString());
            ta.setEditable(false);
            JOptionPane.showMessageDialog(this, new JScrollPane(ta), "My Bookings", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage()); }
    }

    // ---- Rating dialog ----
    private void showRatingDialog(int routeId) {
        Integer[] ratings = {1,2,3,4,5};
        JComboBox<Integer> box = new JComboBox<>(ratings);
        JTextArea comments = new JTextArea(4,20);
        Object[] form = {"Rating (1-5):", box, "Comments:", new JScrollPane(comments)};
        int opt = JOptionPane.showConfirmDialog(this, form, "Rate Route", JOptionPane.OK_CANCEL_OPTION);
        if (opt == JOptionPane.OK_OPTION) {
            int r = (int) box.getSelectedItem();
            String c = comments.getText().trim();
            try {
                PreparedStatement ps = conn.prepareStatement("INSERT INTO feedback(user_id,route_id,rating,comments) VALUES(?,?,?,?)");
                ps.setInt(1, loggedUserId);
                ps.setInt(2, routeId);
                ps.setInt(3, r);
                ps.setString(4, c);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Thanks for rating!");
                refreshRoutesTable();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error saving rating: " + ex.getMessage());
            }
        }
    }

    // ---- Booking page placeholder (not used heavily) ----
    private JPanel buildBookingPanel() {
        JPanel p = new JPanel(new BorderLayout());
        JLabel l = new JLabel("Use Routes -> select route -> Book Selected", SwingConstants.CENTER);
        p.add(l, BorderLayout.CENTER);
        JButton back = new JButton("Back");
        back.addActionListener(e -> cards.show(cardPanel, "routes"));
        p.add(back, BorderLayout.SOUTH);
        return p;
    }

    // ---- Feedback page (list user's feedbacks) ----
    private JPanel buildFeedbackPanel() {
        JPanel p = new JPanel(new BorderLayout());
        JTextArea ta = new JTextArea();
        ta.setEditable(false);
        JButton refresh = new JButton("Refresh My Feedbacks");
        refresh.addActionListener(e -> {
            if (loggedUserId == -1) { JOptionPane.showMessageDialog(this, "Login to view your feedbacks"); return; }
            try {
                PreparedStatement ps = conn.prepareStatement("SELECT f.id, r.source, r.destination, f.rating, f.comments, f.submitted_at " +
                        "FROM feedback f JOIN routes r ON f.route_id = r.id WHERE f.user_id = ? ORDER BY f.submitted_at DESC");
                ps.setInt(1, loggedUserId);
                ResultSet rs = ps.executeQuery();
                StringBuilder sb = new StringBuilder();
                while (rs.next()) {
                    sb.append(String.format("Feedback ID: %d | Route: %s ➜ %s | Rating: %d\n%s\nSubmitted: %s\n\n",
                            rs.getInt(1), rs.getString(2), rs.getString(3), rs.getInt(4), rs.getString(5), rs.getString(6)));
                }
                ta.setText(sb.toString());
            } catch (Exception ex) { ta.setText("Error: " + ex.getMessage()); }
        });
        p.add(new JScrollPane(ta), BorderLayout.CENTER);
        JPanel bottom = new JPanel(new FlowLayout());
        JButton back = new JButton("Back");
        back.addActionListener(e -> cards.show(cardPanel, "routes"));
        bottom.add(refresh); bottom.add(back);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    // ---- Admin Panel ----
    private JPanel adminPanel;
    private JTextArea adminArea;
    private JPanel buildAdminPanel() {
        adminPanel = new JPanel(new BorderLayout());
        adminArea = new JTextArea();
        adminArea.setEditable(false);
        adminPanel.add(new JScrollPane(adminArea), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout());
        JButton refresh = new JButton("Refresh");
        JButton back = new JButton("Back");
        JButton showUsers = new JButton("Show Users");
        JButton showBookings = new JButton("Show Bookings");
        refresh.addActionListener(e -> refreshAdminPanel());
        back.addActionListener(e -> cards.show(cardPanel, "home"));
        showUsers.addActionListener(e -> showAllUsers());
        showBookings.addActionListener(e -> showAllBookings());
        buttons.add(showUsers); buttons.add(showBookings); buttons.add(refresh); buttons.add(back);
        adminPanel.add(buttons, BorderLayout.SOUTH);
        return adminPanel;
    }

    private void refreshAdminPanel() {
        try {
            // total income
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("SELECT IFNULL(SUM(total_fare),0) FROM bookings");
            double income = 0;
            if (rs.next()) income = rs.getDouble(1);

            // most popular route
            ResultSet rp = st.executeQuery("SELECT r.source, r.destination, COUNT(b.id) AS cnt FROM routes r LEFT JOIN bookings b ON r.id = b.route_id GROUP BY r.id ORDER BY cnt DESC LIMIT 1");
            String popular = "—";
            if (rp.next()) popular = rp.getString(1) + " ➜ " + rp.getString(2) + " (" + rp.getInt(3) + " bookings)";

            // counts
            ResultSet c1 = st.executeQuery("SELECT COUNT(*) FROM users"); c1.next(); int uc = c1.getInt(1);
            ResultSet c2 = st.executeQuery("SELECT COUNT(*) FROM routes"); c2.next(); int rc = c2.getInt(1);
            ResultSet c3 = st.executeQuery("SELECT COUNT(*) FROM bookings"); c3.next(); int bc = c3.getInt(1);

            StringBuilder sb = new StringBuilder();
            sb.append("=== Admin Dashboard ===\n\n");
            sb.append(String.format("Total Users: %d\nTotal Routes: %d\nTotal Bookings: %d\nTotal Income: ₹%.2f\nPopular Route: %s\n", uc, rc, bc, income, popular));
            adminArea.setText(sb.toString());
        } catch (Exception ex) { adminArea.setText("Error: " + ex.getMessage()); }
    }

    private void showAllUsers() {
        try {
            PreparedStatement ps = conn.prepareStatement("SELECT id,name,email,user_type FROM users");
            ResultSet rs = ps.executeQuery();
            StringBuilder sb = new StringBuilder("Users:\n\n");
            while (rs.next()) sb.append(String.format("%d | %s | %s | %s\n", rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4)));
            adminArea.setText(sb.toString());
        } catch (Exception ex) { adminArea.setText("Error: " + ex.getMessage()); }
    }

    private void showAllBookings() {
        try {
            PreparedStatement ps = conn.prepareStatement("SELECT b.id, u.name, r.source, r.destination, b.seats, b.total_fare, b.booking_time " +
                    "FROM bookings b JOIN users u ON b.user_id=u.id JOIN routes r ON b.route_id=r.id ORDER BY b.booking_time DESC");
            ResultSet rs = ps.executeQuery();
            StringBuilder sb = new StringBuilder("Bookings:\n\n");
            while (rs.next()) {
                sb.append(String.format("ID:%d | User:%s | %s ➜ %s | Seats:%d | ₹%.2f | %s\n",
                        rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5), rs.getDouble(6), rs.getString(7)));
            }
            adminArea.setText(sb.toString());
        } catch (Exception ex) { adminArea.setText("Error: " + ex.getMessage()); }
    }

    // ---------------- main ----------------
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            BusApp app = new BusApp();
            app.setVisible(true);
        });
}
}
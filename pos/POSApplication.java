
package pos;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;

public class POSApplication {

    private User currentUser;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new POSApplication().showLogin());
    }

    // LOGIN
    private void showLogin() {
        JFrame f = new JFrame("Convenience Store POS - Login");
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.setSize(380, 230);
        f.setLocationRelativeTo(null);

        JPanel p = new JPanel(new GridLayout(3, 2, 8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(25, 25, 25, 25));

        JTextField user = new JTextField();
        JPasswordField pass = new JPasswordField();
        JButton login = new JButton("Login");

        p.add(new JLabel("Username:"));
        p.add(user);
        p.add(new JLabel("Password:"));
        p.add(pass);
        p.add(new JLabel(""));
        p.add(login);

        login.addActionListener(e -> {
            String sql = "SELECT id, username, role FROM users WHERE username=? AND password=?";

            try (Connection c = DBConnection.getConnection();
                 PreparedStatement s = c.prepareStatement(sql)) {

                s.setString(1, user.getText().trim());
                s.setString(2, new String(pass.getPassword()));

                try (ResultSet r = s.executeQuery()) {
                    if (r.next()) {
                        currentUser = "ADMIN".equals(r.getString("role"))
                                ? new Admin(r.getInt("id"), r.getString("username"))
                                : new Cashier(r.getInt("id"), r.getString("username"));

                        f.dispose();
                        showDashboard();
                    } else {
                        JOptionPane.showMessageDialog(f, "Invalid username or password.");
                    }
                }

            } catch (SQLException ex) {
                error(f, ex);
            }
        });

        f.setContentPane(p);
        f.setVisible(true);
    }

    // DASHBOARD
    private void showDashboard() {
        JFrame f = new JFrame("Convenience Store POS Management System");
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.setSize(1000, 650);
        f.setLocationRelativeTo(null);

        JLabel welcome = new JLabel(
                currentUser.getWelcomeMessage() + " | " + currentUser.getRole()
        );

        JButton logout = new JButton("Logout");

        logout.addActionListener(e -> {
            f.dispose();
            currentUser = null;
            showLogin();
        });

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        top.add(welcome);
        top.add(logout, BorderLayout.EAST);

        JTabbedPane tabs = new JTabbedPane();

        tabs.addTab("Products", products(f));
        tabs.addTab("New Sale", sales(f));
        tabs.addTab("Transactions", transactions(f));
        tabs.addTab("Sales Reports", reports(f));

        f.add(top, BorderLayout.NORTH);
        f.add(tabs);
        f.setVisible(true);
    }

    // PRODUCT MANAGEMENT
    private JPanel products(JFrame parent) {
        JPanel panel = new JPanel(new BorderLayout(8, 8));

        DefaultTableModel m = model(
                "ID", "Product Name", "Category", "Price", "Stock"
        );

        JTable table = new JTable(m);

        JTextField name = new JTextField(10);
        JTextField cat = new JTextField(9);
        JTextField price = new JTextField(6);
        JTextField stock = new JTextField(5);
        JTextField search = new JTextField(9);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));

        form.add(new JLabel("Name"));
        form.add(name);
        form.add(new JLabel("Category"));
        form.add(cat);
        form.add(new JLabel("Price"));
        form.add(price);
        form.add(new JLabel("Stock"));
        form.add(stock);

        JButton add = new JButton("Add");
        JButton update = new JButton("Update");
        JButton del = new JButton("Delete");
        JButton clear = new JButton("Clear");
        JButton find = new JButton("Search");
        JButton refresh = new JButton("Refresh");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));

        for (JButton b : new JButton[]{add, update, del, clear}) {
            buttons.add(b);
        }

        buttons.add(new JLabel("Search name"));
        buttons.add(search);
        buttons.add(find);
        buttons.add(refresh);

        Runnable load = () -> loadProducts(parent, m, "");

        table.getSelectionModel().addListSelectionListener(e -> {
            int r = table.getSelectedRow();

            if (!e.getValueIsAdjusting() && r >= 0) {
                name.setText("" + m.getValueAt(r, 1));
                cat.setText("" + m.getValueAt(r, 2));
                price.setText("" + m.getValueAt(r, 3));
                stock.setText("" + m.getValueAt(r, 4));
            }
        });

        // ADD PRODUCT
        add.addActionListener(e -> {
            if (!validProduct(parent, name, cat, price, stock)) {
                return;
            }

            String q = "INSERT INTO products(product_name,category,price,stock_qty) VALUES(?,?,?,?)";

            try (Connection c = DBConnection.getConnection();
                 PreparedStatement s = c.prepareStatement(q)) {

                s.setString(1, name.getText().trim());
                s.setString(2, cat.getText().trim());
                s.setDouble(3, Double.parseDouble(price.getText()));
                s.setInt(4, Integer.parseInt(stock.getText()));

                s.executeUpdate();

                msg(parent, "Product added.");
                load.run();
                clear(name, cat, price, stock);

            } catch (SQLException ex) {
                error(parent, ex);
            }
        });

        // UPDATE PRODUCT
        update.addActionListener(e -> {
            int r = table.getSelectedRow();

            if (r < 0) {
                msg(parent, "Select a product first.");
                return;
            }

            if (!validProduct(parent, name, cat, price, stock)) {
                return;
            }

            String q = "UPDATE products SET product_name=?,category=?,price=?,stock_qty=? WHERE product_id=?";

            try (Connection c = DBConnection.getConnection();
                 PreparedStatement s = c.prepareStatement(q)) {

                s.setString(1, name.getText().trim());
                s.setString(2, cat.getText().trim());
                s.setDouble(3, Double.parseDouble(price.getText()));
                s.setInt(4, Integer.parseInt(stock.getText()));
                s.setInt(5, Integer.parseInt("" + m.getValueAt(r, 0)));

                s.executeUpdate();

                msg(parent, "Product updated.");
                load.run();

            } catch (SQLException ex) {
                error(parent, ex);
            }
        });

        // DELETE PRODUCT
        del.addActionListener(e -> {
            int r = table.getSelectedRow();

            if (r < 0) {
                msg(parent, "Select a product first.");
                return;
            }

            if (JOptionPane.showConfirmDialog(
                    parent,
                    "Delete this product?",
                    "Confirm",
                    JOptionPane.YES_NO_OPTION
            ) != JOptionPane.YES_OPTION) {
                return;
            }

            try (Connection c = DBConnection.getConnection();
                 PreparedStatement s = c.prepareStatement(
                         "DELETE FROM products WHERE product_id=?"
                 )) {

                s.setInt(1, Integer.parseInt("" + m.getValueAt(r, 0)));
                s.executeUpdate();

                msg(parent, "Product deleted.");
                load.run();

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(
                        parent,
                        "Cannot delete a product used in previous sales.\n" + ex.getMessage()
                );
            }
        });

        clear.addActionListener(e -> {
            clear(name, cat, price, stock);
            table.clearSelection();
        });

        find.addActionListener(e ->
                loadProducts(parent, m, search.getText().trim())
        );

        refresh.addActionListener(e -> load.run());

        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(table));
        panel.add(buttons, BorderLayout.SOUTH);

        load.run();

        return panel;
    }

    private void loadProducts(Component parent, DefaultTableModel m, String term) {
        m.setRowCount(0);

        String q = "SELECT product_id,product_name,category,price,stock_qty " +
                "FROM products WHERE product_name LIKE ? ORDER BY product_name";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement s = c.prepareStatement(q)) {

            s.setString(1, "%" + term + "%");

            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    m.addRow(new Object[]{
                            r.getInt(1),
                            r.getString(2),
                            r.getString(3),
                            r.getDouble(4),
                            r.getInt(5)
                    });
                }
            }

        } catch (SQLException ex) {
            error(parent, ex);
        }
    }

    // SALES
    private JPanel sales(JFrame parent) {
        JPanel panel = new JPanel(new BorderLayout(8, 8));

        JComboBox<Product> products = new JComboBox<>();
        JTextField qty = new JTextField("1", 5);
        JTextField cash = new JTextField(8);

        JButton reload = new JButton("Reload Products");
        JButton add = new JButton("Add Item");
        JButton remove = new JButton("Remove Item");
        JButton checkout = new JButton("Complete Sale");

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));

        top.add(new JLabel("Product"));
        top.add(products);
        top.add(new JLabel("Quantity"));
        top.add(qty);
        top.add(add);
        top.add(reload);

        DefaultTableModel m = model(
                "Product ID", "Product", "Unit Price", "Quantity", "Line Total"
        );

        JTable table = new JTable(m);
        JLabel totalLabel = new JLabel("Total: ₱0.00");

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        bottom.add(remove);
        bottom.add(totalLabel);
        bottom.add(new JLabel("Cash"));
        bottom.add(cash);
        bottom.add(checkout);

        // LOAD PRODUCTS
        Runnable load = () -> {
            products.removeAllItems();

            try (Connection c = DBConnection.getConnection();
                 PreparedStatement s = c.prepareStatement(
                         "SELECT product_id,product_name,price,stock_qty " +
                                 "FROM products WHERE stock_qty>0 ORDER BY product_name"
                 );
                 ResultSet r = s.executeQuery()) {

                while (r.next()) {
                    products.addItem(new Product(
                            r.getInt(1),
                            r.getString(2),
                            r.getDouble(3),
                            r.getInt(4)
                    ));
                }

            } catch (SQLException ex) {
                error(parent, ex);
            }
        };

        Runnable total = () ->
                totalLabel.setText(String.format("Total: ₱%.2f", cartTotal(m)));

        // ADD ITEM TO CART
        add.addActionListener(e -> {
            Product p = (Product) products.getSelectedItem();

            if (p == null) {
                msg(parent, "No products in stock.");
                return;
            }

            try {
                int n = Integer.parseInt(qty.getText().trim());

                if (n <= 0 || n > p.stock) {
                    throw new NumberFormatException();
                }

                int row = -1;

                for (int i = 0; i < m.getRowCount(); i++) {
                    if (Integer.parseInt("" + m.getValueAt(i, 0)) == p.id) {
                        row = i;
                    }
                }

                if (row >= 0) {
                    int newQty = Integer.parseInt("" + m.getValueAt(row, 3)) + n;

                    if (newQty > p.stock) {
                        msg(parent, "Quantity exceeds available stock.");
                        return;
                    }

                    m.setValueAt(newQty, row, 3);
                    m.setValueAt(newQty * p.price, row, 4);

                } else {
                    m.addRow(new Object[]{
                            p.id, p.name, p.price, n, p.price * n
                    });
                }

                total.run();

            } catch (NumberFormatException ex) {
                msg(parent, "Enter a valid quantity within available stock.");
            }
        });

        // REMOVE ITEM
        remove.addActionListener(e -> {
            int r = table.getSelectedRow();

            if (r >= 0) {
                m.removeRow(r);
                total.run();
            } else {
                msg(parent, "Select an item to remove.");
            }
        });

        // CHECKOUT
        checkout.addActionListener(e -> {
            if (m.getRowCount() == 0) {
                msg(parent, "Cart is empty.");
                return;
            }

            double sum = cartTotal(m);
            double paid;

            try {
                paid = Double.parseDouble(cash.getText().trim());

                if (!Double.isFinite(paid) || paid < sum) {
                    throw new NumberFormatException();
                }

            } catch (NumberFormatException ex) {
                msg(parent, "Cash must be a valid amount at least equal to the total.");
                return;
            }

            if (JOptionPane.showConfirmDialog(
                    parent,
                    String.format(
                            "Total ₱%.2f\nCash ₱%.2f\nChange ₱%.2f\nComplete sale?",
                            sum, paid, paid - sum
                    ),
                    "Confirm Sale",
                    JOptionPane.YES_NO_OPTION
            ) != JOptionPane.YES_OPTION) {
                return;
            }

            try (Connection c = DBConnection.getConnection()) {
                c.setAutoCommit(false);

                try {
                    int saleId;

                    // SAVE SALE
                    try (PreparedStatement s = c.prepareStatement(
                            "INSERT INTO sales(user_id,subtotal,discount,total_amount) " +
                                    "VALUES(?,?,0,?)",
                            Statement.RETURN_GENERATED_KEYS
                    )) {
                        s.setInt(1, currentUser.getId());
                        s.setDouble(2, sum);
                        s.setDouble(3, sum);
                        s.executeUpdate();

                        try (ResultSet k = s.getGeneratedKeys()) {
                            if (!k.next()) {
                                throw new SQLException("Sale ID not generated.");
                            }

                            saleId = k.getInt(1);
                        }
                    }

                    // SAVE ORDER ITEMS AND UPDATE STOCK
                    for (int i = 0; i < m.getRowCount(); i++) {
                        int pid = Integer.parseInt("" + m.getValueAt(i, 0));
                        int n = Integer.parseInt("" + m.getValueAt(i, 3));
                        double unit = Double.parseDouble("" + m.getValueAt(i, 2));

                        try (PreparedStatement s = c.prepareStatement(
                                "SELECT stock_qty FROM products WHERE product_id=? FOR UPDATE"
                        )) {
                            s.setInt(1, pid);

                            try (ResultSet r = s.executeQuery()) {
                                if (!r.next() || r.getInt(1) < n) {
                                    throw new SQLException(
                                            "Insufficient stock for " + m.getValueAt(i, 1)
                                    );
                                }
                            }
                        }

                        try (PreparedStatement s = c.prepareStatement(
                                "INSERT INTO order_items(sale_id,product_id,quantity,unit_price,line_total) " +
                                        "VALUES(?,?,?,?,?)"
                        )) {
                            s.setInt(1, saleId);
                            s.setInt(2, pid);
                            s.setInt(3, n);
                            s.setDouble(4, unit);
                            s.setDouble(5, unit * n);
                            s.executeUpdate();
                        }

                        try (PreparedStatement s = c.prepareStatement(
                                "UPDATE products SET stock_qty=stock_qty-? WHERE product_id=?"
                        )) {
                            s.setInt(1, n);
                            s.setInt(2, pid);
                            s.executeUpdate();
                        }
                    }

                    // SAVE PAYMENT
                    try (PreparedStatement s = c.prepareStatement(
                            "INSERT INTO payments(sale_id,payment_method,amount_paid,change_amount) " +
                                    "VALUES(?,'CASH',?,?)"
                    )) {
                        s.setInt(1, saleId);
                        s.setDouble(2, paid);
                        s.setDouble(3, paid - sum);
                        s.executeUpdate();
                    }

                    c.commit();

                    msg(parent, String.format(
                            "Sale completed!\nTransaction No.: %d\nTotal: ₱%.2f\nChange: ₱%.2f",
                            saleId, sum, paid - sum
                    ));

                    m.setRowCount(0);
                    cash.setText("");
                    total.run();
                    load.run();

                } catch (Exception ex) {
                    c.rollback();
                    throw ex;

                } finally {
                    c.setAutoCommit(true);
                }

            } catch (Exception ex) {
                error(parent, ex);
            }
        });

        reload.addActionListener(e -> load.run());

        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(table));
        panel.add(bottom, BorderLayout.SOUTH);

        load.run();

        return panel;
    }

    // TRANSACTIONS
    private JPanel transactions(JFrame parent) {
        JPanel p = new JPanel(new BorderLayout());

        DefaultTableModel m = model(
                "Sale ID", "Cashier", "Date", "Subtotal",
                "Discount", "Total", "Method", "Paid", "Change"
        );

        JTable t = new JTable(m);
        JButton refresh = new JButton("Refresh");

        refresh.addActionListener(e -> loadTransactions(parent, m));

        p.add(new JScrollPane(t));
        p.add(refresh, BorderLayout.SOUTH);

        loadTransactions(parent, m);

        return p;
    }

    private void loadTransactions(Component parent, DefaultTableModel m) {
        m.setRowCount(0);

        String q = "SELECT s.sale_id,u.username,s.sale_date,s.subtotal," +
                "s.discount,s.total_amount,p.payment_method,p.amount_paid,p.change_amount " +
                "FROM sales s JOIN users u ON s.user_id=u.id " +
                "LEFT JOIN payments p ON p.sale_id=s.sale_id " +
                "ORDER BY s.sale_id DESC";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement s = c.prepareStatement(q);
             ResultSet r = s.executeQuery()) {

            while (r.next()) {
                m.addRow(new Object[]{
                        r.getInt(1),
                        r.getString(2),
                        r.getTimestamp(3),
                        r.getDouble(4),
                        r.getDouble(5),
                        r.getDouble(6),
                        r.getString(7),
                        r.getDouble(8),
                        r.getDouble(9)
                });
            }

        } catch (SQLException ex) {
            error(parent, ex);
        }
    }

    // SALES REPORTS
    private JPanel reports(JFrame parent) {
        JPanel p = new JPanel(new BorderLayout(8, 8));

        JTextField date = new JTextField(LocalDate.now().toString(), 12);
        JButton generate = new JButton("Generate Daily Report");

        JTextArea out = new JTextArea();
        out.setEditable(false);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));

        top.add(new JLabel("Date (YYYY-MM-DD)"));
        top.add(date);
        top.add(generate);

        generate.addActionListener(e -> {
            try {
                LocalDate.parse(date.getText().trim());

                StringBuilder b = new StringBuilder(
                        "CONVENIENCE STORE - DAILY SALES REPORT\n" +
                                "Date: " + date.getText() + "\n\n"
                );

                try (Connection c = DBConnection.getConnection();
                     PreparedStatement s = c.prepareStatement(
                             "SELECT COUNT(*),COALESCE(SUM(total_amount),0) " +
                                     "FROM sales WHERE DATE(sale_date)=?"
                     )) {

                    s.setString(1, date.getText().trim());

                    try (ResultSet r = s.executeQuery()) {
                        r.next();

                        b.append("Transactions: ")
                                .append(r.getInt(1))
                                .append("\nTotal Sales: ₱")
                                .append(String.format("%.2f", r.getDouble(2)))
                                .append("\n");
                    }
                }

                b.append("\nPRODUCT SALES\n");

                try (Connection c = DBConnection.getConnection();
                     PreparedStatement s = c.prepareStatement(
                             "SELECT p.product_name,SUM(oi.quantity),SUM(oi.line_total) " +
                                     "FROM order_items oi " +
                                     "JOIN sales sa ON sa.sale_id=oi.sale_id " +
                                     "JOIN products p ON p.product_id=oi.product_id " +
                                     "WHERE DATE(sa.sale_date)=? " +
                                     "GROUP BY p.product_id,p.product_name " +
                                     "ORDER BY SUM(oi.quantity) DESC"
                     )) {

                    s.setString(1, date.getText().trim());

                    try (ResultSet r = s.executeQuery()) {
                        while (r.next()) {
                            b.append(r.getString(1))
                                    .append(" | Qty: ")
                                    .append(r.getInt(2))
                                    .append(" | Sales: ₱")
                                    .append(String.format("%.2f", r.getDouble(3)))
                                    .append("\n");
                        }
                    }
                }

                out.setText(b.toString());

            } catch (Exception ex) {
                msg(parent, "Enter a valid date as YYYY-MM-DD.");
            }
        });

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(out));

        return p;
    }

    // VALIDATE PRODUCT INPUT
    private boolean validProduct(
            Component parent,
            JTextField n,
            JTextField c,
            JTextField p,
            JTextField s
    ) {
        if (n.getText().trim().isEmpty() ||
                c.getText().trim().isEmpty()) {

            msg(parent, "Name and category are required.");
            return false;
        }

        try {
            double price = Double.parseDouble(p.getText());
            int stock = Integer.parseInt(s.getText());

            if (!Double.isFinite(price) || price <= 0 || stock < 0) {
                throw new NumberFormatException();
            }

            return true;

        } catch (NumberFormatException ex) {
            msg(parent, "Price must be positive and stock must be zero or greater.");
            return false;
        }
    }

    // HELPER METHODS
    private static DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
    }

    private static double cartTotal(DefaultTableModel m) {
        double x = 0;

        for (int i = 0; i < m.getRowCount(); i++) {
            x += Double.parseDouble("" + m.getValueAt(i, 4));
        }

        return x;
    }

    private static void clear(JTextField... f) {
        for (JTextField x : f) {
            x.setText("");
        }
    }

    private static void msg(Component c, String s) {
        JOptionPane.showMessageDialog(c, s);
    }

    private static void error(Component c, Exception e) {
        JOptionPane.showMessageDialog(
                c,
                "Database error. Check MySQL and DBConnection settings.\n" + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }

    // PRODUCT OBJECT
    private static class Product {
        int id;
        int stock;
        String name;
        double price;

        Product(int i, String n, double p, int s) {
            id = i;
            name = n;
            price = p;
            stock = s;
        }

        public String toString() {
            return id + " - " + name +
                    " (₱" + String.format("%.2f", price) +
                    ", stock " + stock + ")";
        }
    }
}

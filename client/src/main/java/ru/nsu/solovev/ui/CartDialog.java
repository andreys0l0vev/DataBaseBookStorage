package ru.nsu.solovev.ui;

import ru.nsu.solovev.models.CartItem;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.List;

public class CartDialog extends JDialog {
    private boolean confirmed = false;
    private final List<CartItem> cartItems;

    public CartDialog(Frame parent, List<CartItem> cartItems) {
        super(parent, "Корзина", true);
        this.cartItems = cartItems;
        initComponents();
        setSize(600, 400);
        setLocationRelativeTo(parent);
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        CartTableModel model = new CartTableModel();
        JTable table = new JTable(model);
        table.setRowHeight(25);
        table.getColumnModel().getColumn(0).setPreferredWidth(300);
        table.getColumnModel().getColumn(3).setPreferredWidth(100);

        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);

        double total = cartItems.stream().mapToDouble(CartItem::getSubtotal).sum();
        int totalCopies = cartItems.stream().mapToInt(CartItem::getQuantity).sum();

        JPanel bottomPanel = new JPanel(new BorderLayout());
        JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        infoPanel.add(new JLabel("Всего книг: " + totalCopies + " | Итого: "));
        JLabel totalLabel = new JLabel(String.format("%.2f руб.", total));
        totalLabel.setFont(new Font("Dialog", Font.BOLD, 14));
        totalLabel.setForeground(new Color(0, 100, 0));
        infoPanel.add(totalLabel);
        bottomPanel.add(infoPanel, BorderLayout.WEST);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        JButton editButton = new JButton("Продолжить выбор");
        editButton.addActionListener(e -> {
            confirmed = false;
            dispose();
        });
        buttonPanel.add(editButton);

        JButton confirmButton = new JButton("Оформить заказ");
        confirmButton.setBackground(new Color(50, 150, 50));
        confirmButton.setForeground(Color.BLACK);
        confirmButton.addActionListener(e -> {
            confirmed = true;
            dispose();
        });
        buttonPanel.add(confirmButton);

        bottomPanel.add(buttonPanel, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    public boolean isConfirmed() { return confirmed; }

    class CartTableModel extends AbstractTableModel {
        private final String[] columns = {"Название книги", "Цена", "Кол-во", "Сумма"};

        @Override
        public int getRowCount() { return cartItems.size(); }

        @Override
        public int getColumnCount() { return columns.length; }

        @Override
        public String getColumnName(int col) { return columns[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            CartItem item = cartItems.get(row);
            switch (col) {
                case 0: return item.getBook().getBookName();
                case 1: return String.format("%.2f руб.", item.getBook().getCost());
                case 2: return item.getQuantity();
                case 3: return String.format("%.2f руб.", item.getSubtotal());
                default: return null;
            }
        }
    }
}
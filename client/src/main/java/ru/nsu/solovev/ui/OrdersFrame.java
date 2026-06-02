package ru.nsu.solovev.ui;

import ru.nsu.solovev.api.ApiClient;
import ru.nsu.solovev.models.Order;
import ru.nsu.solovev.models.OrderBook;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.List;

public class OrdersFrame extends JFrame {
    private final ApiClient apiClient;
    private final List<Order> orders;

    public OrdersFrame(ApiClient apiClient, List<Order> orders) {
        this.apiClient = apiClient;
        this.orders = orders;

        setTitle("Мои заказы");
        setSize(900, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        initComponents();
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        if (orders == null || orders.isEmpty()) {
            JLabel emptyLabel = new JLabel("У вас пока нет заказов", SwingConstants.CENTER);
            emptyLabel.setFont(new Font("Dialog", Font.BOLD, 16));
            emptyLabel.setForeground(Color.GRAY);
            add(emptyLabel, BorderLayout.CENTER);
            return;
        }

        OrdersTableModel model = new OrdersTableModel();
        JTable table = new JTable(model);
        table.setRowHeight(25);
        table.getTableHeader().setFont(new Font("Dialog", Font.BOLD, 12));

        table.getColumnModel().getColumn(0).setPreferredWidth(80);  // №
        table.getColumnModel().getColumn(1).setPreferredWidth(120); // Статус
        table.getColumnModel().getColumn(2).setPreferredWidth(100); // Стоимость
        table.getColumnModel().getColumn(3).setPreferredWidth(130); // Способ оплаты
        table.getColumnModel().getColumn(4).setPreferredWidth(150); // Филиал

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                int row = table.rowAtPoint(evt.getPoint());
                if (row >= 0 && evt.getClickCount() == 2) {
                    showOrderDetails(orders.get(row));
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JLabel infoLabel = new JLabel("💡 Двойной клик по заказу для просмотра деталей");
        infoLabel.setForeground(Color.GRAY);
        bottomPanel.add(infoLabel);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private void showOrderDetails(Order order) {
        StringBuilder details = new StringBuilder();
        details.append("═══════════════════════════════════════════════════\n");
        details.append("ЗАКАЗ №").append(order.getOrderId()).append("\n");
        details.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        details.append("Дата выдачи: ").append(order.getIssueTimestamp() != null ? order.getIssueTimestamp() : "—").append("\n");
        details.append("Стоимость: ").append(String.format("%.2f руб.", order.getCost())).append("\n");
        details.append("Способ оплаты: ").append(order.getPaymentMethod()).append("\n");
        details.append("Филиал: ").append(order.getBranchAddress()).append("\n");
        details.append("Статус: ").append(order.getOrderStatusRussian()).append("\n");
        details.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        details.append("КНИГИ В ЗАКАЗЕ:\n");

        if (order.getBooks() != null && !order.getBooks().isEmpty()) {
            for (OrderBook book : order.getBooks()) {
                details.append(String.format("   • %s — %d шт.\n",
                        book.getBookName(),
                        book.getCopiesCount()));
            }
        } else {
            details.append("   Информация о книгах отсутствует\n");
        }

        details.append("═══════════════════════════════════════════════════\n");

        JTextArea textArea = new JTextArea(details.toString());
        textArea.setEditable(false);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        textArea.setMargin(new Insets(10, 10, 10, 10));

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(500, 400));

        JOptionPane.showMessageDialog(this, scrollPane, "Детали заказа №" + order.getOrderId(),
                JOptionPane.INFORMATION_MESSAGE);
    }

    class OrdersTableModel extends AbstractTableModel {
        private final String[] columns = {"№ заказа", "Статус", "Стоимость", "Способ оплаты", "Филиал"};

        @Override
        public int getRowCount() { return orders.size(); }

        @Override
        public int getColumnCount() { return columns.length; }

        @Override
        public String getColumnName(int col) { return columns[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            Order order = orders.get(row);
            switch (col) {
                case 0: return order.getOrderId();
                case 1: return order.getOrderStatusRussian();
                case 2: return String.format("%.2f руб.", order.getCost());
                case 3: return order.getPaymentMethod();
                case 4: return order.getBranchAddress();
                default: return null;
            }
        }
    }
}
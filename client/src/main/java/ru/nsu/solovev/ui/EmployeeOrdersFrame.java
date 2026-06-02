package ru.nsu.solovev.ui;

import ru.nsu.solovev.api.ApiClient;
import ru.nsu.solovev.api.ApiResponse;
import ru.nsu.solovev.models.Employee;
import ru.nsu.solovev.models.Order;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class EmployeeOrdersFrame extends JFrame {
    private final Employee employee;
    private final ApiClient apiClient;
    private JTable ordersTable;
    private DefaultTableModel tableModel;
    private List<Order> orders;

    public EmployeeOrdersFrame(Employee employee, ApiClient apiClient) {
        this.employee = employee;
        this.apiClient = apiClient;

        setTitle("Управление заказами - Филиал №" + employee.getBranch());
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        JPanel infoPanel = new JPanel(new BorderLayout());
        infoPanel.setBorder(BorderFactory.createTitledBorder("Информация"));
        JLabel branchLabel = new JLabel("Филиал: " + employee.getBranchAddress());
        branchLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        infoPanel.add(branchLabel, BorderLayout.WEST);
        add(infoPanel, BorderLayout.NORTH);

        String[] columns = {"№ заказа", "Клиент", "Стоимость, руб.", "Статус", "Дата выдачи"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        ordersTable = new JTable(tableModel);
        ordersTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ordersTable.getTableHeader().setReorderingAllowed(false);
        ordersTable.setRowHeight(25);

        ordersTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) { // Двойной клик
                    int selectedRow = ordersTable.getSelectedRow();
                    if (selectedRow != -1 && orders != null && selectedRow < orders.size()) {
                        showOrderDetailsDialog(orders.get(selectedRow));
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(ordersTable);
        add(scrollPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout());

        JButton refreshButton = new JButton("Обновить список");
        refreshButton.addActionListener(e -> loadOrders());
        buttonPanel.add(refreshButton);

        JButton backButton = new JButton("Назад");
        backButton.addActionListener(e -> dispose());
        buttonPanel.add(backButton);

        add(buttonPanel, BorderLayout.SOUTH);

        loadOrders();
    }

    private void loadOrders() {
        try {
            orders = apiClient.getBranchOrders(employee.getBranch());
            tableModel.setRowCount(0);

            if (orders != null && !orders.isEmpty()) {
                for (Order order : orders) {
                    String clientName = getClientName(order);
                    String issueDate = order.getIssueTimestamp() != null && !order.getIssueTimestamp().isEmpty() &&
                            !order.getIssueTimestamp().equals("null") ?
                            order.getIssueTimestamp().substring(0, Math.min(10, order.getIssueTimestamp().length())) : "—";

                    Object[] row = {
                            order.getOrderId(),
                            clientName,
                            String.format("%.2f", order.getCost()),
                            order.getOrderStatusRussian(),
                            issueDate
                    };
                    tableModel.addRow(row);
                }
            } else {
                tableModel.addRow(new Object[]{"Нет заказов", "", "", "", ""});
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Ошибка загрузки заказов: " + e.getMessage(),
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    private String getClientName(Order order) {
        if (order.getCustomer() != null && !order.getCustomer().isEmpty()) {
            return order.getCustomer();
        }
        return "Неизвестный клиент";
    }

    private void showOrderDetailsDialog(Order order) {
        if (order == null) return;

        String details = String.format(
                "═══════════════════════════════════════════════════════════════\n" +
                        "ИНФОРМАЦИЯ О ЗАКАЗЕ №%d\n" +
                        "═══════════════════════════════════════════════════════════════\n" +
                        "Номер заказа: %d\n" +
                        "Клиент: %s\n" +
                        "Стоимость: %.2f руб.\n" +
                        "Статус: %s\n" +
                        "Способ оплаты: %s\n" +
                        "Филиал: %s\n" +
                        "%s" +
                        "\n" +
                        "═══════════════════════════════════════════════════════════════\n" +
                        "СОСТАВ ЗАКАЗА\n" +
                        "═══════════════════════════════════════════════════════════════\n" +
                        "%s" +
                        "\n" +
                        "═══════════════════════════════════════════════════════════════",
                order.getOrderId(),
                order.getOrderId(),
                order.getCustomer() != null ? order.getCustomer() : "Не указан",
                order.getCost(),
                order.getOrderStatusRussian(),
                order.getPaymentMethod() != null ? order.getPaymentMethod() : "Не указан",
                order.getBranchAddress() != null && !order.getBranchAddress().equals("null") ? order.getBranchAddress() : "Адрес не указан",
                (order.getIssueTimestamp() != null && !order.getIssueTimestamp().isEmpty() && !order.getIssueTimestamp().equals("null"))
                        ? String.format("Дата выдачи: %s\n", order.getIssueTimestamp()) : "",
                buildBooksList(order.getBooks())
        );

        JTextArea textArea = new JTextArea(details);
        textArea.setEditable(false);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        textArea.setMargin(new Insets(10, 10, 10, 10));

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(650, 550));

        JPanel buttonPanel = new JPanel(new FlowLayout());

        String currentStatus = order.getOrderStatus();
        boolean canChange = currentStatus.equals("forming") || currentStatus.equals("ready for issue");

        if (canChange) {
            JButton changeStatusButton = new JButton("Изменить статус");
            changeStatusButton.setBackground(Color.GREEN);
            changeStatusButton.setForeground(Color.BLACK);
            changeStatusButton.setFont(new Font("Arial", Font.BOLD, 12));
            changeStatusButton.addActionListener(e -> {
                ((JDialog) SwingUtilities.getWindowAncestor((JButton) e.getSource())).dispose();
                changeOrderStatus(order);
            });
            buttonPanel.add(changeStatusButton);
        }

        JButton closeButton = new JButton("Закрыть");
        closeButton.addActionListener(e -> ((JDialog) SwingUtilities.getWindowAncestor((JButton) e.getSource())).dispose());
        buttonPanel.add(closeButton);

        JDialog dialog = new JDialog(this, "Детали заказа №" + order.getOrderId(), true);
        dialog.setLayout(new BorderLayout(10, 10));
        dialog.add(scrollPane, BorderLayout.CENTER);
        dialog.add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private String buildBooksList(List<ru.nsu.solovev.models.OrderBook> books) {
        if (books == null || books.isEmpty()) {
            return "Информация о книгах недоступна";
        }

        StringBuilder sb = new StringBuilder();
        int itemNum = 1;
        for (ru.nsu.solovev.models.OrderBook book : books) {
            sb.append(String.format("%d. %s\n", itemNum++,
                    book.getBookName() != null ? book.getBookName() : "Название неизвестно"));
            sb.append(String.format("   ISBN: %s\n", book.getIsbn()));
            sb.append(String.format("   Количество: %d шт.\n", book.getCopiesCount()));
            if (itemNum - 1 < books.size()) {
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    private void changeOrderStatus(Order order) {
        String currentStatus = order.getOrderStatus();

        // определяем возможный следующий статус
        String nextStatus = getNextStatus(currentStatus);

        if (nextStatus == null) {
            JOptionPane.showMessageDialog(this,
                    "Невозможно изменить статус заказа \"" + order.getOrderStatusRussian() + "\"\n\n" +
                            "• Статус 'В доставке' изменяется автоматически при поступлении книг\n" +
                            "• Статус 'Выдан' является конечным",
                    "Информация",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String nextStatusRussian = getStatusRussian(nextStatus);
        String actionDescription = nextStatus.equals("ready for issue") ?
                "заказ будет готов к выдаче клиенту" :
                "заказ будет отмечен как выданный клиенту";

        int confirm = JOptionPane.showConfirmDialog(this,
                "Заказ №" + order.getOrderId() + "\n" +
                        "Текущий статус: " + order.getOrderStatusRussian() + "\n\n" +
                        "После изменения статуса на \"" + nextStatusRussian + "\"\n" +
                        actionDescription + ".\n\n" +
                        "Продолжить?",
                "Подтверждение изменения статуса",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                ApiResponse response = apiClient.changeOrderStatus(
                        order.getOrderId(),
                        employee.getPhoneNumber(),
                        nextStatus
                );

                if (response.isSuccess()) {
                    JOptionPane.showMessageDialog(this,
                            "Статус заказа №" + order.getOrderId() + " успешно изменён на \"" + nextStatusRussian + "\"",
                            "Успех",
                            JOptionPane.INFORMATION_MESSAGE);
                    loadOrders(); // Обновляем список
                } else {
                    JOptionPane.showMessageDialog(this,
                            "Ошибка изменения статуса:\n" + response.getMessage(),
                            "Ошибка",
                            JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this,
                        "Ошибка: " + e.getMessage(),
                        "Ошибка",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private String getNextStatus(String currentStatus) {
        switch (currentStatus) {
            case "forming":
                return "ready for issue";
            case "ready for issue":
                return "issued";
            case "in delivery":
                return null; // нельзя менять - система сама переводит в forming
            case "issued":
                return null; // конечный статус
            default:
                return null;
        }
    }

    private String getStatusRussian(String status) {
        switch (status) {
            case "forming": return "Формируется";
            case "ready for issue": return "Готов к выдаче";
            case "issued": return "Выдан";
            case "in delivery": return "В доставке";
            default: return status;
        }
    }
}
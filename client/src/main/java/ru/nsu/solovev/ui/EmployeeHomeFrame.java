package ru.nsu.solovev.ui;

import ru.nsu.solovev.api.ApiClient;
import ru.nsu.solovev.models.BranchInventory;
import ru.nsu.solovev.models.Employee;

import javax.swing.*;
import java.awt.*;

public class EmployeeHomeFrame extends JFrame {
    private final Employee employee;
    private final ApiClient apiClient;

    public EmployeeHomeFrame(Employee employee, ApiClient apiClient) {
        this.employee = employee;
        this.apiClient = apiClient;

        setTitle("Книжный магазин - Панель сотрудника");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(600, 500);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel welcomeLabel = new JLabel("Добро пожаловать, " + employee.getFullName() + "!");
        welcomeLabel.setFont(new Font("Arial", Font.BOLD, 16));
        topPanel.add(welcomeLabel, BorderLayout.WEST);

        JButton logoutButton = new JButton("Выйти");
        logoutButton.addActionListener(e -> {
            new RoleSelectionFrame().setVisible(true);
            dispose();
        });
        topPanel.add(logoutButton, BorderLayout.EAST);

        add(topPanel, BorderLayout.NORTH);

        JPanel infoPanel = new JPanel(new GridBagLayout());
        infoPanel.setBorder(BorderFactory.createTitledBorder("Информация о филиале"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        infoPanel.add(new JLabel("ФИО сотрудника:"), gbc);
        gbc.gridx = 1;
        JLabel employeeInfo = new JLabel(employee.getFullName());
        employeeInfo.setFont(new Font("Arial", Font.PLAIN, 12));
        infoPanel.add(employeeInfo, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        infoPanel.add(new JLabel("Номер телефона:"), gbc);
        gbc.gridx = 1;
        infoPanel.add(new JLabel(employee.getPhoneNumber()), gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        infoPanel.add(new JLabel("Филиал №:"), gbc);
        gbc.gridx = 1;
        infoPanel.add(new JLabel(String.valueOf(employee.getBranch())), gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        infoPanel.add(new JLabel("Адрес филиала:"), gbc);
        gbc.gridx = 1;
        String address = employee.getBranchAddress() != null ? employee.getBranchAddress() : "Не указан";
        infoPanel.add(new JLabel(address), gbc);

        add(infoPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new GridLayout(2, 1, 10, 10));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 20, 20));

        JButton ordersButton = new JButton("Управление заказами филиала");
        ordersButton.setFont(new Font("Arial", Font.BOLD, 14));
        ordersButton.addActionListener(e -> {
            new EmployeeOrdersFrame(employee, apiClient).setVisible(true);
        });
        buttonPanel.add(ordersButton);

        JButton inventoryButton = new JButton("Просмотр склада филиала");
        inventoryButton.setFont(new Font("Arial", Font.PLAIN, 14));
        inventoryButton.addActionListener(e -> {
            try {
                ru.nsu.solovev.models.BranchInventory inventory =
                        apiClient.getBranchInventory(employee.getBranch());
                if (inventory != null) {
                    showInventoryDialog(inventory);
                }
                else {
                    JOptionPane.showMessageDialog(this,
                            "Не удалось загрузить информацию о складе",
                            "Ошибка",
                            JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        "Ошибка загрузки склада: " + ex.getMessage(),
                        "Ошибка",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
        buttonPanel.add(inventoryButton);

        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void showInventoryDialog(BranchInventory inventory) {
        if (inventory == null) return;

        StringBuilder sb = new StringBuilder();
        sb.append("═══════════════════════════════════════════════════════════════\n");
        sb.append("СКЛАД ФИЛИАЛА №").append(inventory.getBranchNumber()).append("\n");
        sb.append("═══════════════════════════════════════════════════════════════\n");
        sb.append("Адрес: ").append(inventory.getBranchAddress()).append("\n\n");

        if (inventory.getBatches() != null && !inventory.getBatches().isEmpty()) {
            for (BranchInventory.Batch batch : inventory.getBatches()) {
                sb.append("═══════════════════════════════════════════════════════════════\n");
                sb.append("ПАРТИЯ №").append(batch.getBatchNumber()).append("\n");
                sb.append("═══════════════════════════════════════════════════════════════\n");
                sb.append("Дата поступления: ").append(batch.getDateReceipt()).append("\n\n");

                if (batch.getBooks() != null && !batch.getBooks().isEmpty()) {
                    sb.append("СОДЕРЖИМОЕ ПАРТИИ:\n");
                    sb.append("-".repeat(50)).append("\n");

                    int bookNum = 1;
                    for (ru.nsu.solovev.models.Book book : batch.getBooks()) {
                        sb.append(bookNum++).append(". ").append(book.getBookName()).append("\n");
                        sb.append("   ISBN: ").append(book.getIsbn()).append("\n");
                        sb.append("   Количество: ").append(book.getCopiesCount()).append(" шт.\n");
                        sb.append("   Цена: ").append(String.format("%.2f", book.getCost())).append(" руб.\n");
                        if (book.getAuthorsList() != null && !book.getAuthorsList().isEmpty()) {
                            sb.append("   Авторы: ").append(book.getAuthorsList()).append("\n");
                        }
                        sb.append("\n");
                    }
                } else {
                    sb.append("Нет книг в этой партии\n\n");
                }
            }
        } else {
            sb.append("═══════════════════════════════════════════════════════════════\n");
            sb.append("Нет партий на складе\n");
        }

        sb.append("═══════════════════════════════════════════════════════════════\n");

        JTextArea textArea = new JTextArea(sb.toString());
        textArea.setEditable(false);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        textArea.setMargin(new Insets(10, 10, 10, 10));

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(850, 650));

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton closeButton = new JButton("Закрыть");
        closeButton.addActionListener(e -> ((JDialog) SwingUtilities.getWindowAncestor((JButton) e.getSource())).dispose());
        buttonPanel.add(closeButton);

        JDialog dialog = new JDialog(this, "Склад филиала №" + inventory.getBranchNumber(), true);
        dialog.setLayout(new BorderLayout(10, 10));
        dialog.add(scrollPane, BorderLayout.CENTER);
        dialog.add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
}
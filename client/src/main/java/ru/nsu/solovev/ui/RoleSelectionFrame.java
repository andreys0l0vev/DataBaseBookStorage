package ru.nsu.solovev.ui;

import ru.nsu.solovev.api.*;

import javax.swing.*;
import java.awt.*;

public class RoleSelectionFrame extends JFrame {

    public RoleSelectionFrame() {
        setTitle("Книжный магазин - Выбор роли");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 200);
        setLocationRelativeTo(null);
        setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        JLabel titleLabel = new JLabel("Выберите роль:");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        add(titleLabel, gbc);

        JButton clientButton = new JButton("Клиент");
        clientButton.setFont(new Font("Arial", Font.PLAIN, 14));
        clientButton.setPreferredSize(new Dimension(150, 40));
        clientButton.addActionListener(e -> {
            new LoginRegistrationFrame().setVisible(true);
            dispose();
        });
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        add(clientButton, gbc);

        JButton employeeButton = new JButton("Сотрудник");
        employeeButton.setFont(new Font("Arial", Font.PLAIN, 14));
        employeeButton.setPreferredSize(new Dimension(150, 40));
        employeeButton.addActionListener(e -> {
            new EmployeeLoginFrame().setVisible(true);
            dispose();
        });
        gbc.gridx = 1;
        gbc.gridy = 1;
        add(employeeButton, gbc);

        JButton healthButton = new JButton("Проверить связь");
        healthButton.addActionListener(e -> checkServerConnection());
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        add(healthButton, gbc);
    }

    private void checkServerConnection() {
        try {
            ApiClient api = new ApiClient();
            ApiResponse response = api.healthCheck();
            if (response.isSuccess()) {
                JOptionPane.showMessageDialog(this,
                        "Сервер работает!\n" + response.getMessage(),
                        "Связь установлена",
                        JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this,
                        "Ошибка: " + response.getMessage(),
                        "Ошибка связи",
                        JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Не удалось подключиться к серверу:\n" + e.getMessage(),
                    "Ошибка связи",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
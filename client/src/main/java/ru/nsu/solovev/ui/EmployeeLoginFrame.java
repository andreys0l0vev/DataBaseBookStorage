package ru.nsu.solovev.ui;

import ru.nsu.solovev.api.ApiClient;
import ru.nsu.solovev.api.ApiResponse;
import ru.nsu.solovev.models.Employee;

import javax.swing.*;
import java.awt.*;

public class EmployeeLoginFrame extends JFrame {
    private JTextField phoneField;
    private final ApiClient apiClient = new ApiClient();

    public EmployeeLoginFrame() {
        setTitle("Книжный магазин - Вход сотрудника");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(350, 200);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        JPanel mainPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        mainPanel.add(new JLabel("Номер телефона:"), gbc);

        gbc.gridx = 1;
        gbc.gridy = 0;
        phoneField = new JTextField(20);
        mainPanel.add(phoneField, gbc);

        JButton loginButton = new JButton("Войти");
        loginButton.addActionListener(e -> performLogin());

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(loginButton);

        JButton backButton = new JButton("Назад");
        backButton.addActionListener(e -> {
            new RoleSelectionFrame().setVisible(true);
            dispose();
        });
        buttonPanel.add(backButton);

        add(mainPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void performLogin() {
        String phone = phoneField.getText().trim();

        if (phone.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Введите номер телефона",
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            ApiResponse response = apiClient.loginEmployee(phone);
            if (response.isSuccess()) {
                Employee employee = apiClient.extractEmployeeFromResponse(response);
                if (employee != null) {
                    ApiResponse branchResponse = apiClient.getEmployeeBranch(phone);
                    if (branchResponse.isSuccess()) {
                        ru.nsu.solovev.models.Branch branch = apiClient.extractBranchFromResponse(branchResponse);
                        if (branch != null) {
                            employee.setBranchAddress(branch.getAddress());
                        }
                    }
                    new EmployeeHomeFrame(employee, apiClient).setVisible(true);
                    dispose();
                } else {
                    JOptionPane.showMessageDialog(this,
                            "Ошибка получения данных сотрудника",
                            "Ошибка",
                            JOptionPane.ERROR_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(this,
                        "Ошибка входа: " + response.getMessage(),
                        "Ошибка",
                        JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Ошибка подключения к серверу:\n" + e.getMessage(),
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
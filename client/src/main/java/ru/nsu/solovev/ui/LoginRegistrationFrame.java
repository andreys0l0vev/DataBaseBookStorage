package ru.nsu.solovev.ui;

import ru.nsu.solovev.api.ApiClient;
import ru.nsu.solovev.api.ApiResponse;
import ru.nsu.solovev.models.Client;

import javax.swing.*;
import java.awt.*;

public class LoginRegistrationFrame extends JFrame {
    private JTextField phoneField;
    private JTextField firstNameField;
    private JTextField lastNameField;
    private JTextField patronymicField;
    private JTextField birthDateField;
    private JPanel registrationPanel;
    private JButton actionButton;
    private boolean isLoginMode = true;
    private final ApiClient apiClient = new ApiClient();

    public LoginRegistrationFrame() {
        setTitle("Книжный магазин - Вход");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 350);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // панель выбора режима
        JPanel modePanel = new JPanel(new FlowLayout());
        JButton loginButton = new JButton("Войти");
        JButton registerButton = new JButton("Зарегистрироваться");

        loginButton.addActionListener(e -> switchToLogin());
        registerButton.addActionListener(e -> switchToRegister());

        modePanel.add(loginButton);
        modePanel.add(registerButton);

        // основная панель с полями
        JPanel mainPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 10, 5, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // номер телефона (обязателен)
        gbc.gridx = 0;
        gbc.gridy = 0;
        mainPanel.add(new JLabel("Номер телефона:"), gbc);

        gbc.gridx = 1;
        gbc.gridy = 0;
        phoneField = new JTextField(20);
        mainPanel.add(phoneField, gbc);

        // панель для дополнительных полей (только для регистрации, только для клиента)
        registrationPanel = new JPanel(new GridBagLayout());

        gbc.gridx = 0;
        gbc.gridy = 0;
        registrationPanel.add(new JLabel("Фамилия:"), gbc);
        gbc.gridx = 1;
        gbc.gridy = 0;
        lastNameField = new JTextField(20);
        registrationPanel.add(lastNameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        registrationPanel.add(new JLabel("Имя:"), gbc);
        gbc.gridx = 1;
        gbc.gridy = 1;
        firstNameField = new JTextField(20);
        registrationPanel.add(firstNameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        registrationPanel.add(new JLabel("Отчество:"), gbc);
        gbc.gridx = 1;
        gbc.gridy = 2;
        patronymicField = new JTextField(20);
        registrationPanel.add(patronymicField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        registrationPanel.add(new JLabel("Дата рождения (ГГГГ-ММ-ДД):"), gbc);
        gbc.gridx = 1;
        gbc.gridy = 3;
        birthDateField = new JTextField(20);
        registrationPanel.add(birthDateField, gbc);

        actionButton = new JButton("Войти");
        actionButton.addActionListener(e -> performAction());

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(actionButton);

        JPanel contentPanel = new JPanel(new BorderLayout(10, 10));
        contentPanel.add(mainPanel, BorderLayout.NORTH);
        contentPanel.add(registrationPanel, BorderLayout.CENTER);
        contentPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(modePanel, BorderLayout.NORTH);
        add(contentPanel, BorderLayout.CENTER);

        // по умолчанию - режим входа
        switchToLogin();
    }

    private void switchToLogin() {
        isLoginMode = true;
        actionButton.setText("Войти");
        registrationPanel.setVisible(false);
        pack();
        setSize(400, 250);
    }

    private void switchToRegister() {
        isLoginMode = false;
        actionButton.setText("Зарегистрироваться");
        registrationPanel.setVisible(true);
        pack();
        setSize(400, 350);
    }

    private void performAction() {
        String phone = phoneField.getText().trim();

        if (phone.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Номер телефона обязателен для заполнения",
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            if (isLoginMode) {
                // вход
                ApiResponse response = apiClient.loginClient(phone);
                if (response.isSuccess()) {
                    Client client = apiClient.extractClientFromResponse(response);
                    if (client != null) {
                        new ClientHomeFrame(client, apiClient).setVisible(true);
                        this.dispose();
                    } else {
                        JOptionPane.showMessageDialog(this,
                                "Ошибка получения данных клиента",
                                "Ошибка",
                                JOptionPane.ERROR_MESSAGE);
                    }
                } else {
                    JOptionPane.showMessageDialog(this,
                            "Ошибка входа: " + response.getMessage(),
                            "Ошибка",
                            JOptionPane.ERROR_MESSAGE);
                }
            } else {
                // регистрация
                String firstName = firstNameField.getText().trim();
                String lastName = lastNameField.getText().trim();
                String patronymic = patronymicField.getText().trim();
                String birthDate = birthDateField.getText().trim();

                ApiResponse response = apiClient.registerClient(
                        phone, firstName, lastName, patronymic, birthDate
                );

                if (response.isSuccess()) {
                    JOptionPane.showMessageDialog(this,
                            "Регистрация успешна! Выполняется вход...",
                            "Успех",
                            JOptionPane.INFORMATION_MESSAGE);

                    // сразу выполняем вход
                    ApiResponse loginResponse = apiClient.loginClient(phone);
                    if (loginResponse.isSuccess()) {
                        Client client = apiClient.extractClientFromResponse(loginResponse);
                        if (client != null) {
                            new ClientHomeFrame(client, apiClient).setVisible(true);
                            this.dispose();
                        }
                    }
                } else {
                    JOptionPane.showMessageDialog(this,
                            "Ошибка регистрации: " + response.getMessage(),
                            "Ошибка",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Ошибка подключения к серверу:\n" + e.getMessage(),
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
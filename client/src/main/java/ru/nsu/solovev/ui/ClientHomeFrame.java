package ru.nsu.solovev.ui;

import javax.swing.*;
import java.awt.*;

import  ru.nsu.solovev.models.*;
import ru.nsu.solovev.api.*;

public class ClientHomeFrame extends JFrame {
    private Client currentClient;
    private final ApiClient apiClient;

    public ClientHomeFrame(Client client, ApiClient apiClient) {
        this.currentClient = client;
        this.apiClient = apiClient;

        setTitle("Личный кабинет библиотеки");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridLayout(4, 1, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel welcomeLabel = new JLabel("Добро пожаловать, " + client.getFirstName() + "!", SwingConstants.CENTER);
        welcomeLabel.setFont(new Font("Arial", Font.BOLD, 16));

        JButton profileBtn = new JButton("Мой Профиль");
        JButton booksBtn = new JButton("Список книг");

        profileBtn.addActionListener(e -> openProfile());
        booksBtn.addActionListener(e -> {
            BookListFrame bookListFrame = new BookListFrame(apiClient, currentClient.getPhoneNumber(), this);
            bookListFrame.setVisible(true);
        });

        panel.add(welcomeLabel);
        panel.add(profileBtn);
        panel.add(booksBtn);
        add(panel);
    }

    private void openProfile() {
        ClientInfoFrame clientInfoFrame = new ClientInfoFrame(this, currentClient, apiClient);
        clientInfoFrame.setVisible(true);
    }

    public void updateCurrentClient(Client client) {
        this.currentClient = client;
    }
}

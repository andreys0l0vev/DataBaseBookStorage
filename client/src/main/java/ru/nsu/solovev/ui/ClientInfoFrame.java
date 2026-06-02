package ru.nsu.solovev.ui;

import ru.nsu.solovev.api.ApiClient;
import ru.nsu.solovev.api.ApiResponse;
import ru.nsu.solovev.models.*;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;

public class ClientInfoFrame extends JDialog {
    private final ApiClient apiClient;
    private Client client;
    private final ClientHomeFrame parent;

    private JTextField fNameField, lNameField, patField, birthField;

    public ClientInfoFrame(ClientHomeFrame parent, Client client, ApiClient apiClient) {
        super(parent, "Профиль пользователя", true);
        this.parent = parent;
        this.client = client;
        this.apiClient = apiClient;

        setSize(350, 400);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridLayout(6, 2, 5, 5));
        form.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        form.add(new JLabel("Телефон:"));
        form.add(new JLabel(client.getPhoneNumber())); // телефон менять нельзя (PK)

        fNameField = new JTextField(client.getFirstName());
        lNameField = new JTextField(client.getLastName());
        patField = new JTextField(client.getPatronymic());
        birthField = new JTextField(client.getBirthDate());

        form.add(new JLabel("Имя:")); form.add(fNameField);
        form.add(new JLabel("Фамилия:")); form.add(lNameField);
        form.add(new JLabel("Отчество:")); form.add(patField);
        form.add(new JLabel("Дата рожд. (YYYY-MM-DD):")); form.add(birthField);

        JButton saveBtn = new JButton("Сохранить изменения");
        saveBtn.addActionListener(e -> performUpdate());

        add(form, BorderLayout.CENTER);
        add(saveBtn, BorderLayout.SOUTH);
    }

    private void performUpdate() {
        try {
            ApiResponse response = apiClient.updateClient(
                    client.getPhoneNumber(),
                    fNameField.getText(),
                    lNameField.getText(),
                    patField.getText(),
                    birthField.getText()
            );

            if (response.isSuccess()) {
                JOptionPane.showMessageDialog(this, "Данные обновлены!");
                // обновляем локальный объект клиента
                client.setFirstName(fNameField.getText());
                client.setLastName(lNameField.getText());
                client.setPatronymic(patField.getText());
                client.setBirthDate(birthField.getText());
                parent.updateCurrentClient(client);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Ошибка: " + response.getMessage());
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Ошибка связи с сервером");
        }
    }
}

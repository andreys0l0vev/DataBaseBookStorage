package ru.nsu.solovev;

import ru.nsu.solovev.ui.RoleSelectionFrame;
import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        // настройка внешнего вида под систему
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        // запускаем UI
        SwingUtilities.invokeLater(() -> {
            RoleSelectionFrame frame = new RoleSelectionFrame();
            frame.setVisible(true);
        });
    }
}
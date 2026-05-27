package com.synceditor.client;

import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.GridLayout;

public final class ClientMain {
    private ClientMain() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String host = args.length > 0 ? args[0] : "127.0.0.1";
            String portText = args.length > 1 ? args[1] : "4567";
            String user = args.length > 2 ? args[2] : System.getProperty("user.name", "User");

            JTextField hostField = new JTextField(host);
            JTextField portField = new JTextField(portText);
            JTextField userField = new JTextField(user);
            JPanel panel = new JPanel(new GridLayout(0, 1, 6, 6));
            panel.add(new JLabel("Server host"));
            panel.add(hostField);
            panel.add(new JLabel("Server port"));
            panel.add(portField);
            panel.add(new JLabel("User name"));
            panel.add(userField);

            int result = JOptionPane.showConfirmDialog(null, panel, "Connect to SyncEditor", JOptionPane.OK_CANCEL_OPTION);
            if (result != JOptionPane.OK_OPTION) {
                return;
            }

            String username = userField.getText().trim();
            if (username.isEmpty()) {
                username = "User";
            }
            int port = Integer.parseInt(portField.getText().trim());
            EditorFrame frame = new EditorFrame(hostField.getText().trim(), port, username);
            frame.setVisible(true);
        });
    }
}

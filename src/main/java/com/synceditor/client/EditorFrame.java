package com.synceditor.client;

import com.synceditor.common.Message;
import com.synceditor.common.MessageType;
import com.synceditor.common.WordDocumentService;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;

public final class EditorFrame extends JFrame {
    private final String username;
    private final ClientConnection connection;
    private final JTextArea editor = new JTextArea();
    private final DefaultListModel<String> usersModel = new DefaultListModel<>();
    private final JLabel statusLabel = new JLabel("Not connected");
    private final JLabel lockLabel = new JLabel("Editor: none");
    private final JButton requestLockButton = new JButton("Request Edit");
    private final JButton releaseLockButton = new JButton("Finish Edit");
    private final JButton importWordButton = new JButton("Upload Word");
    private final JButton exportWordButton = new JButton("Export Word");
    private boolean remoteUpdating;
    private boolean hasEditLock;
    private boolean loggedIn;
    private final Timer syncTimer;

    public EditorFrame(String host, int port, String username) {
        super("SyncEditor - " + username);
        this.username = username;
        this.connection = new ClientConnection(host, port, username, this::handleMessage);
        this.syncTimer = new Timer(350, event -> sendTextUpdate());
        this.syncTimer.setRepeats(false);

        buildUi(host, port);
        bindActions();
        connect();
    }

    private void buildUi(String host, int port) {
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setSize(1000, 680);
        setLocationRelativeTo(null);

        editor.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 15));
        editor.setLineWrap(true);
        editor.setWrapStyleWord(true);
        editor.setEditable(false);

        JList<String> users = new JList<>(usersModel);
        JPanel sidePanel = new JPanel(new BorderLayout(8, 8));
        sidePanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        sidePanel.add(new JLabel("Online Users"), BorderLayout.NORTH);
        sidePanel.add(new JScrollPane(users), BorderLayout.CENTER);

        JPanel connectionPanel = new JPanel(new GridLayout(0, 1, 4, 4));
        connectionPanel.add(new JLabel("Server: " + host + ":" + port));
        connectionPanel.add(new JLabel("User: " + username));
        connectionPanel.add(lockLabel);
        sidePanel.add(connectionPanel, BorderLayout.SOUTH);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        toolbar.add(requestLockButton);
        toolbar.add(releaseLockButton);
        toolbar.add(importWordButton);
        toolbar.add(exportWordButton);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.add(toolbar, BorderLayout.NORTH);
        mainPanel.add(new JScrollPane(editor), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        bottom.add(statusLabel, BorderLayout.CENTER);
        mainPanel.add(bottom, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, sidePanel, mainPanel);
        splitPane.setDividerLocation(210);
        add(splitPane, BorderLayout.CENTER);
        updateEditState();
    }

    private void bindActions() {
        requestLockButton.addActionListener(event -> connection.send(new Message(MessageType.LOCK_REQUEST, username, username)));
        releaseLockButton.addActionListener(event -> connection.send(new Message(MessageType.LOCK_RELEASE, username, "")));
        importWordButton.addActionListener(event -> importWord());
        exportWordButton.addActionListener(event -> exportWord());
        editor.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                queueSync();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                queueSync();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                queueSync();
            }
        });
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                connection.close();
            }
        });
    }

    private void connect() {
        try {
            connection.connect();
            statusLabel.setText("Connected");
        } catch (Exception ex) {
            statusLabel.setText("Connection failed");
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Connection failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleMessage(Message message) {
        switch (message.getType()) {
            case LOGIN_OK:
                loggedIn = true;
                statusLabel.setText("Logged in as " + message.getPayload());
                updateEditState();
                break;
            case TEXT_UPDATE:
                if (username.equals(message.getSender()) && editor.getText().equals(message.getPayload())) {
                    break;
                }
                int caretPosition = editor.getCaretPosition();
                remoteUpdating = true;
                try {
                    editor.setText(message.getPayload());
                    editor.setCaretPosition(Math.min(caretPosition, editor.getDocument().getLength()));
                } finally {
                    remoteUpdating = false;
                }
                break;
            case LOCK_GRANTED:
                hasEditLock = true;
                statusLabel.setText("You can edit now");
                updateEditState();
                break;
            case LOCK_DENIED:
                hasEditLock = false;
                String editorName = message.getPayload().isEmpty() ? "another user" : message.getPayload();
                statusLabel.setText("Editing is held by " + editorName);
                updateEditState();
                JOptionPane.showMessageDialog(
                        this,
                        editorName + " is editing now. Please wait until the edit lock is released.",
                        "Edit lock unavailable",
                        JOptionPane.INFORMATION_MESSAGE);
                break;
            case LOCK_STATE:
                hasEditLock = username.equals(message.getPayload());
                lockLabel.setText(message.getPayload().isEmpty() ? "Editor: none" : "Editor: " + message.getPayload());
                updateEditState();
                break;
            case USER_LIST:
                usersModel.clear();
                if (!message.getPayload().isEmpty()) {
                    for (String user : message.getPayload().split(",")) {
                        usersModel.addElement(user);
                    }
                }
                break;
            case STATUS:
                statusLabel.setText(message.getPayload());
                break;
            case ERROR:
                if (!connection.isConnected()) {
                    loggedIn = false;
                    hasEditLock = false;
                    updateEditState();
                }
                statusLabel.setText(message.getPayload());
                JOptionPane.showMessageDialog(this, message.getPayload(), "SyncEditor", JOptionPane.WARNING_MESSAGE);
                break;
            default:
                break;
        }
    }

    private void queueSync() {
        if (!remoteUpdating && hasEditLock) {
            syncTimer.restart();
        }
    }

    private void sendTextUpdate() {
        if (hasEditLock) {
            connection.send(new Message(MessageType.TEXT_UPDATE, username, editor.getText()));
        }
    }

    private void updateEditState() {
        editor.setEditable(loggedIn && hasEditLock);
        releaseLockButton.setEnabled(loggedIn && hasEditLock);
        importWordButton.setEnabled(loggedIn && hasEditLock);
        requestLockButton.setEnabled(loggedIn && !hasEditLock);
        exportWordButton.setEnabled(loggedIn);
    }

    private void importWord() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Word document (*.docx)", "docx"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            String text = WordDocumentService.readDocx(file);
            remoteUpdating = true;
            editor.setText(text);
            remoteUpdating = false;
            connection.send(new Message(MessageType.WORD_UPLOAD, username, text));
            statusLabel.setText("Uploaded Word: " + file.getName());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Word upload failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void exportWord() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Word document (*.docx)", "docx"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".docx")) {
            file = new File(file.getParentFile(), file.getName() + ".docx");
        }
        try {
            WordDocumentService.writeDocx(file, editor.getText());
            statusLabel.setText("Exported Word: " + file.getName());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Word export failed", JOptionPane.ERROR_MESSAGE);
        }
    }
}

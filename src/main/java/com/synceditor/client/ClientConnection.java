package com.synceditor.client;

import com.synceditor.common.Message;
import com.synceditor.common.MessageType;
import com.synceditor.common.Protocol;

import javax.swing.SwingUtilities;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.function.Consumer;

public final class ClientConnection {
    private final String host;
    private final int port;
    private final String username;
    private final Consumer<Message> messageConsumer;
    private Socket socket;
    private DataOutputStream out;
    private volatile boolean connected;

    public ClientConnection(String host, int port, String username, Consumer<Message> messageConsumer) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.messageConsumer = messageConsumer;
    }

    public void connect() throws IOException {
        socket = new Socket(host, port);
        out = new DataOutputStream(socket.getOutputStream());
        connected = true;
        DataInputStream in = new DataInputStream(socket.getInputStream());
        send(new Message(MessageType.LOGIN, username, username));

        Thread reader = new Thread(() -> {
            try {
                Message message;
                while ((message = Protocol.read(in)) != null) {
                    Message current = message;
                    SwingUtilities.invokeLater(() -> messageConsumer.accept(current));
                }
            } catch (IOException ex) {
                connected = false;
                SwingUtilities.invokeLater(() -> messageConsumer.accept(
                        new Message(MessageType.ERROR, "client", "Disconnected: " + ex.getMessage())));
            }
        }, "server-reader");
        reader.setDaemon(true);
        reader.start();
    }

    public void send(Message message) {
        try {
            Protocol.write(out, message);
        } catch (IOException ex) {
            connected = false;
            SwingUtilities.invokeLater(() -> messageConsumer.accept(
                    new Message(MessageType.ERROR, "client", "Send failed: " + ex.getMessage())));
        }
    }

    public boolean isConnected() {
        return connected && socket != null && socket.isConnected() && !socket.isClosed();
    }

    public void close() {
        try {
            connected = false;
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
    }
}

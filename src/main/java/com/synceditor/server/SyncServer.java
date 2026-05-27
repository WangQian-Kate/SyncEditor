package com.synceditor.server;

import com.synceditor.common.Message;
import com.synceditor.common.MessageType;
import com.synceditor.common.Protocol;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class SyncServer {
    private final int port;
    private final DocumentManager documentManager = new DocumentManager();
    private final Set<ClientHandler> clients = Collections.synchronizedSet(new HashSet<ClientHandler>());

    public SyncServer(int port) {
        this.port = port;
    }

    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("SyncEditor server listening on port " + port);
            while (true) {
                Socket socket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(socket);
                clients.add(handler);
                new Thread(handler, "client-" + socket.getRemoteSocketAddress()).start();
            }
        }
    }

    private void broadcast(Message message) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                client.send(message);
            }
        }
    }

    private void broadcastExcept(String excludedUser, Message message) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                if (!client.username.equals(excludedUser)) {
                    client.send(message);
                }
            }
        }
    }

    private void broadcastUsersAndLock() {
        broadcast(new Message(MessageType.USER_LIST, "server", documentManager.usersCsv()));
        broadcast(new Message(MessageType.LOCK_STATE, "server", documentManager.getCurrentEditor()));
    }

    private final class ClientHandler implements Runnable {
        private final Socket socket;
        private DataOutputStream out;
        private String username = "";

        private ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (Socket closeable = socket;
                 DataInputStream in = new DataInputStream(closeable.getInputStream());
                 DataOutputStream output = new DataOutputStream(closeable.getOutputStream())) {
                out = output;
                Message login = Protocol.read(in);
                if (login == null || login.getType() != MessageType.LOGIN || login.getPayload().trim().isEmpty()) {
                    send(new Message(MessageType.ERROR, "server", "Login required"));
                    return;
                }
                username = login.getPayload().trim();
                documentManager.addUser(username);
                send(new Message(MessageType.LOGIN_OK, "server", username));
                send(new Message(MessageType.TEXT_UPDATE, "server", documentManager.getText()));
                broadcastUsersAndLock();
                broadcast(new Message(MessageType.STATUS, "server", username + " joined"));

                Message message;
                while ((message = Protocol.read(in)) != null) {
                    handle(message);
                }
            } catch (IOException ex) {
                if (!username.isEmpty()) {
                    System.out.println(username + " disconnected: " + ex.getMessage());
                }
            } finally {
                clients.remove(this);
                if (!username.isEmpty()) {
                    documentManager.removeUser(username);
                    broadcastUsersAndLock();
                    broadcast(new Message(MessageType.STATUS, "server", username + " left"));
                }
            }
        }

        private void handle(Message message) {
            switch (message.getType()) {
                case LOCK_REQUEST:
                    if (documentManager.requestLock(username)) {
                        send(new Message(MessageType.LOCK_GRANTED, "server", username));
                    } else {
                        send(new Message(MessageType.LOCK_DENIED, "server", documentManager.getCurrentEditor()));
                    }
                    broadcastUsersAndLock();
                    break;
                case LOCK_RELEASE:
                    documentManager.releaseLock(username);
                    broadcastUsersAndLock();
                    break;
                case TEXT_UPDATE:
                    if (username.equals(documentManager.getCurrentEditor())) {
                        documentManager.setText(message.getPayload());
                        broadcastExcept(username, new Message(MessageType.TEXT_UPDATE, username, message.getPayload()));
                    } else {
                        send(new Message(MessageType.ERROR, "server", "Edit lock is required before changing text"));
                    }
                    break;
                case WORD_UPLOAD:
                    if (username.equals(documentManager.getCurrentEditor())) {
                        documentManager.setText(message.getPayload());
                        broadcast(new Message(MessageType.TEXT_UPDATE, username, message.getPayload()));
                        broadcast(new Message(MessageType.STATUS, "server", username + " uploaded a Word document"));
                    } else {
                        send(new Message(MessageType.ERROR, "server", "Edit lock is required before uploading Word"));
                    }
                    break;
                default:
                    send(new Message(MessageType.ERROR, "server", "Unsupported command: " + message.getType()));
            }
        }

        private void send(Message message) {
            if (out == null) {
                return;
            }
            try {
                Protocol.write(out, message);
            } catch (IOException ex) {
                clients.remove(this);
            }
        }
    }
}

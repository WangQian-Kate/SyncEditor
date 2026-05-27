package com.synceditor.server;

import java.util.ArrayList;
import java.util.List;

public final class DocumentManager {
    private String text = "";
    private String currentEditor = "";
    private final List<String> onlineUsers = new ArrayList<>();

    public synchronized String getText() {
        return text;
    }

    public synchronized void setText(String text) {
        this.text = text == null ? "" : text;
    }

    public synchronized boolean requestLock(String user) {
        if (currentEditor.isEmpty() || currentEditor.equals(user)) {
            currentEditor = user;
            return true;
        }
        return false;
    }

    public synchronized void releaseLock(String user) {
        if (currentEditor.equals(user)) {
            currentEditor = "";
        }
    }

    public synchronized String getCurrentEditor() {
        return currentEditor;
    }

    public synchronized void addUser(String user) {
        if (!onlineUsers.contains(user)) {
            onlineUsers.add(user);
        }
    }

    public synchronized void removeUser(String user) {
        onlineUsers.remove(user);
        if (currentEditor.equals(user)) {
            currentEditor = "";
        }
    }

    public synchronized String usersCsv() {
        return String.join(",", onlineUsers);
    }
}

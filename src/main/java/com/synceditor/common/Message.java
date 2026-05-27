package com.synceditor.common;

public final class Message {
    private final MessageType type;
    private final String sender;
    private final String payload;

    public Message(MessageType type, String sender, String payload) {
        this.type = type;
        this.sender = sender == null ? "" : sender;
        this.payload = payload == null ? "" : payload;
    }

    public MessageType getType() {
        return type;
    }

    public String getSender() {
        return sender;
    }

    public String getPayload() {
        return payload;
    }
}

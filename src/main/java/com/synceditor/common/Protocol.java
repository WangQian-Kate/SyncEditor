package com.synceditor.common;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class Protocol {
    private static final int MAX_FRAME_BYTES = 20 * 1024 * 1024;

    private Protocol() {
    }

    public static void write(DataOutputStream out, Message message) throws IOException {
        if (out == null) {
            throw new IOException("Not connected to server");
        }
        String wire = message.getType().name()
                + "\n" + encode(message.getSender())
                + "\n" + encode(message.getPayload());
        byte[] data = wire.getBytes(StandardCharsets.UTF_8);
        if (data.length > MAX_FRAME_BYTES) {
            throw new IOException("Message is too large: " + data.length + " bytes");
        }
        synchronized (out) {
            out.writeInt(data.length);
            out.write(data);
            out.flush();
        }
    }

    public static Message read(DataInputStream in) throws IOException {
        int size;
        try {
            size = in.readInt();
        } catch (EOFException ex) {
            return null;
        }
        if (size < 0 || size > MAX_FRAME_BYTES) {
            throw new IOException("Invalid message size: " + size);
        }
        byte[] data = new byte[size];
        in.readFully(data);
        String wire = new String(data, StandardCharsets.UTF_8);
        String[] parts = wire.split("\n", 3);
        if (parts.length != 3) {
            throw new IOException("Malformed message");
        }
        return new Message(MessageType.valueOf(parts[0]), decode(parts[1]), decode(parts[2]));
    }

    private static String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }
}

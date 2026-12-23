package org.chivqsss;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

class WalReplay {
    private final Map<String, byte[]> memTable;
    private int puts;
    private int deletes;
    private long bytes;

    WalReplay(Map<String, byte[]> memTable) {
        this.memTable = memTable;
    }

    String compute(Path walPath) throws IOException {
        try (DataInputStream in = new DataInputStream(Files.newInputStream(walPath))) {
            while (in.available() > 0) {
                readRecord(in);
            }
        }
        return buildReport();
    }

    private void readRecord(DataInputStream in) throws IOException {
        byte operation = in.readByte();
        String key = in.readUTF();

        if (operation == 1) {
            applyPut(in, key);
        } else if (operation == 2) {
            applyDelete(key);
        } else {
            throw new IOException("Unknown operation: " + operation);
        }
    }

    private void applyPut(DataInputStream in, String key) throws IOException {
        int length = in.readInt();
        byte[] value = new byte[length];
        in.readFully(value);
        memTable.put(key, value);
        puts++;
        bytes += length;
    }

    private void applyDelete(String key) {
        memTable.remove(key);
        deletes++;
    }

    private String buildReport() {
        return "put=" + puts + ", delete=" + deletes + ", bytes=" + bytes;
    }
}
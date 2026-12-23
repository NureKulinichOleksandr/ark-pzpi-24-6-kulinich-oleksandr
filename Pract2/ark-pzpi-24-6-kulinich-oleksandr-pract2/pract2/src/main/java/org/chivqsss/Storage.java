package org.chivqsss;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;

public class Storage {
    private final Map<String, byte[]> memTable = new ConcurrentSkipListMap<>();

    public String replay(Path walPath) throws IOException {
        int puts = 0;
        int deletes = 0;
        long bytes = 0;

        try (DataInputStream in = new DataInputStream(Files.newInputStream(walPath))) {
            while (in.available() > 0) {
                byte operation = in.readByte();
                String key = in.readUTF();

                if (operation == 1) {
                    int length = in.readInt();
                    byte[] value = new byte[length];
                    in.readFully(value);
                    memTable.put(key, value);
                    puts++;
                    bytes += length;
                } else if (operation == 2) {
                    memTable.remove(key);
                    deletes++;
                } else { throw new IOException("Unknown operation: " + operation); }
            }
        }

        return "put=" + puts + ", delete=" + deletes + ", bytes=" + bytes;
    }
}
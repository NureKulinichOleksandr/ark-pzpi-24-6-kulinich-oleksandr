package org.chivqsss;

import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws IOException {
        Path walPath = Files.createTempFile("wal", ".log");

        try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(walPath))) {
            out.writeByte(1);
            out.writeUTF("name");
            out.writeInt(3);
            out.write(new byte[]{1, 2, 3});

            out.writeByte(2);
            out.writeUTF("name");
        }

        Storage storage = new Storage();
        System.out.println(storage.replay(walPath));
        Files.delete(walPath);

        MemTable memTable = new MemTable();
        memTable.put("name", new byte[]{1, 2, 3});
        System.out.println("Size: " + memTable.getSizeInBytes());
        memTable.remove("name");
        System.out.println("Size: " + memTable.getSizeInBytes());

        ServerStats stats = new ServerStats();
        stats.addError();
        System.out.println("Errors: " + stats.getErrorCount());
        stats.resetErrorCount();
        System.out.println("Errors: " + stats.getErrorCount());
    }
}

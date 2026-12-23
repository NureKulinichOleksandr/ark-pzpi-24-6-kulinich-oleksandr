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
        return new WalReplay(memTable).compute(walPath);
    }
}

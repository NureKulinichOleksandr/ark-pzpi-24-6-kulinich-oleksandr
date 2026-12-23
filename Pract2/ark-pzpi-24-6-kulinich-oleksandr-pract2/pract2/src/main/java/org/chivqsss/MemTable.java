package org.chivqsss;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;

//public class MemTable {
//    private final Map<String, byte[]> data = new ConcurrentSkipListMap<>();
//    private long sizeInBytes;
//
//    public Map<String, byte[]> getData() {
//        return data;
//    }
//
//    public long getSizeInBytes() {
//        return sizeInBytes;
//    }
//
//    public void setSizeInBytes(long sizeInBytes) {
//        this.sizeInBytes = sizeInBytes;
//    }
//}
// memTable.getData().put("name", value);
// memTable.setSizeInBytes(memTable.getSizeInBytes() + value.length);
//
// memTable.getData().clear(); // лічильник залишився старим
public class MemTable {
    private final Map<String, byte[]> data = new ConcurrentSkipListMap<>();
    private long sizeInBytes;

    public void put(String key, byte[] value) {
        byte[] oldValue = data.put(key, value);
        if (oldValue != null) {
            sizeInBytes -= oldValue.length;
        }
        sizeInBytes += value.length;
    }

    public void remove(String key) {
        byte[] oldValue = data.remove(key);
        if (oldValue != null) {
            sizeInBytes -= oldValue.length;
        }
    }

    public Map<String, byte[]> getData() {
        return Collections.unmodifiableMap(data);
    }

    public long getSizeInBytes() {
        return sizeInBytes;
    }
}
//memTable.put("name", value);
//memTable.getData().clear(); // UnsupportedOperationException

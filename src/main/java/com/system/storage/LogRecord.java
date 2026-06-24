package com.system.storage;

import java.nio.ByteBuffer;
import java.util.zip.CRC32;

public class LogRecord {
    public static byte[] serialize(String key, byte[] value, byte tombstone) {
        byte[] keyBytes = key.getBytes();
        int totalSize = 4 + 1 + 4 + 4 + keyBytes.length + value.length;
        ByteBuffer buffer = ByteBuffer.allocate(totalSize);

        buffer.putInt(0);
        buffer.put(tombstone);
        buffer.putInt(keyBytes.length);
        buffer.putInt(value.length);
        buffer.put(keyBytes);
        buffer.put(value);

        CRC32 crc = new CRC32();
        crc.update(buffer.array(), 4, totalSize - 4);
        buffer.putInt(0, (int) crc.getValue());

        return buffer.array();
    }
}

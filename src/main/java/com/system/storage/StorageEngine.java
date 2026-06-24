package com.system.storage;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.CRC32;

public class StorageEngine {
    public static class IndexEntry {
        public final long fileOffset;
        public final int totalSize;

        public IndexEntry(long fileOffset, int totalSize) {
            this.fileOffset = fileOffset;
            this.totalSize = totalSize;
        }
    }

    private final ConcurrentHashMap<String, IndexEntry> memTable = new ConcurrentHashMap<>();
    private final String walFilePath;
    private final Object fileLock = new Object();
    private RandomAccessFile walFile;

    public StorageEngine(String walFilePath) {
        this.walFilePath = walFilePath;
        try {
            File file = new File(walFilePath);
            if(!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }
            this.walFile = new RandomAccessFile(file, "rw");
        } catch(Exception e) {
            throw new RuntimeException("Failed to initialize WAL file", e);
        }
    }

    public void put(String key, byte[] value) throws Exception {
        byte[] record = LogRecord.serialize(key, value, (byte) 0);
        long offset;

        synchronized (fileLock) {
            offset = walFile.length();
            walFile.seek(offset);
            walFile.write(record);
        }

        memTable.put(key, new IndexEntry(offset, record.length));
    }

    public byte[] get(String key) throws Exception {
        IndexEntry entry = memTable.get(key);
        if(entry == null) return null;

        synchronized (fileLock) {
            walFile.seek(entry.fileOffset);
            byte[] recordBytes = new byte[entry.totalSize];
            walFile.readFully(recordBytes);

            ByteBuffer buffer = ByteBuffer.wrap(recordBytes);
            buffer.getInt();
            byte tombstone = buffer.get();
            if(tombstone == 1) return null;

            int keyLen = buffer.getInt();
            int valLen = buffer.getInt();

            byte[] keyBytes = new byte[keyLen];
            buffer.get(keyBytes);

            byte[] valBytes = new byte[valLen];
            buffer.get(valBytes);
            return valBytes;
        }
    }

    public void delete(String key) throws Exception {
        byte[] record = LogRecord.serialize(key, new byte[0], (byte) 1);
        long offset;

        synchronized (fileLock) {
            offset = walFile.length();
            walFile.seek(offset);
            walFile.write(record);
        }
        memTable.remove(key);
    }

    public void recoverFromWAL() throws Exception {
        long currentOffset = 0;
        long fileLength = walFile.length();
        while(currentOffset < fileLength) {
            walFile.seek(currentOffset);
            byte[] headerBytes = new byte[13];
            if(walFile.read(headerBytes) < 13) break;

            ByteBuffer headerBuffer = ByteBuffer.wrap(headerBytes);
            int storedCRC = headerBuffer.getInt();
            int tombstone = headerBuffer.get();
            int keyLen = headerBuffer.getInt();
            int valLen = headerBuffer.getInt();

            byte[] keyBytes = new byte[keyLen];
            byte[] valBytes = new byte[valLen];
            walFile.readFully(keyBytes);
            walFile.readFully(valBytes);

            int totalRecordSize = 13 + keyLen + valLen;

            CRC32 crc = new CRC32();
            crc.update(headerBytes, 4, 9);
            crc.update(keyBytes);
            crc.update(valBytes);

            if((int) crc.getValue() != storedCRC) {
                System.out.println("Corrupted record ar offset " + currentOffset + ". Truncating.");
                walFile.setLength(currentOffset);
                break;
            }

            String key = new String(keyBytes);
            if(tombstone == 1) {
                memTable.remove(key);
            } else {
                memTable.put(key, new IndexEntry(currentOffset, totalRecordSize));
            }
            currentOffset += totalRecordSize;
        }
        System.out.println("Storage Engine recovery complete. MemTable active keys: " + memTable.size());
    }
 }

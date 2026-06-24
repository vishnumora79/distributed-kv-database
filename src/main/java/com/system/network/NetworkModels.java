package com.system.network;

public class NetworkModels {
    public static class DatabaseRequest {
        private final byte commandType;
        private final String key;
        private final byte[] value;

        public DatabaseRequest(byte commandType, String key, byte[] value) {
            this.commandType = commandType;
            this.key = key;
            this.value = value;
        }

        public byte getCommandType() { return commandType; }
        public String getKey() { return key; }
        public byte[] getValue() { return value; }
    }

    public static class DatabaseResponse {
        private final byte status;
        private final byte[] value;

        public DatabaseResponse(byte status, byte[] value) {
            this.status = status;
            this.value = value;
        }

        public byte getStatus() { return status; }
        public byte[] getValue() { return value; }
    }
}

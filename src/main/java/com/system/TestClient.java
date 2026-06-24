package com.system;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.ByteBuffer;

public class TestClient {
    public static void main(String[] args) throws Exception {
        System.out.println("Connecting to Custom database server on port 8080...");

        try (Socket socket = new Socket("localhost", 8080)) {
            OutputStream out = socket.getOutputStream();
            InputStream in = socket.getInputStream();

            String key = "user";
            byte[] keyBytes = key.getBytes();
            byte[] valBytes = "optum".getBytes();


            int totalFrameLength = 4 + 2 + 1 + 4 + keyBytes.length + valBytes.length;
            ByteBuffer buffer = ByteBuffer.allocate(totalFrameLength);

            buffer.putInt(totalFrameLength);
            buffer.putShort((short) 0xCAFE);
            buffer.put((byte) 1);
            buffer.putInt(keyBytes.length);
            buffer.put(keyBytes);
            buffer.put(valBytes);

            System.out.println("Sending SET request...");
            out.write(buffer.array());
            out.flush();

            byte[] responseHeader = new byte[9];
            in.read(responseHeader);
            System.out.println("Server responsed! Status Code: " + responseHeader[4] + " (0 means Success)");
        }

        try (Socket socket = new Socket("localhost", 8080)) {
            OutputStream out = socket.getOutputStream();
            InputStream in = socket.getInputStream();

            String key = "username";
            byte[] keyBytes = key.getBytes();

            int totalFrameLength = 4 + 2 + 1 + 4 + keyBytes.length;
            ByteBuffer buffer = ByteBuffer.allocate(totalFrameLength);

            buffer.putInt(totalFrameLength);
            buffer.putShort((short) 0xCAFE);
            buffer.put((byte) 2);
            buffer.putInt(keyBytes.length);
            buffer.put(keyBytes);

            System.out.println("\n Sending GET request for key: 'username'...");
            out.write(buffer.array());
            out.flush();

            ByteBuffer responseHeader = ByteBuffer.allocate(9);
            byte[] lenBytes = new byte[4];
            in.read(lenBytes);
            int resLen = ByteBuffer.wrap(lenBytes).getInt();

            byte status = (byte) in.read();

            byte[] valLenBytes = new byte[4];
            in.read(valLenBytes);
            int valLen = ByteBuffer.wrap(valLenBytes).getInt();


            byte[] finalValue = new byte[valLen];
            in.read(finalValue);

            System.out.println("Data retrieved successfully from Disk Engine: " + new String(finalValue));
        }
    }
}

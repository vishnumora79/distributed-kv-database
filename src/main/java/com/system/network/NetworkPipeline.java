package com.system.network;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.MessageToByteEncoder;

import java.util.List;

public class NetworkPipeline {
    private static final short MAGIC_NUMBER = (short) 0xCAFE;

    public static class CustomDecoder extends ByteToMessageDecoder {
        @Override
        protected void decode(ChannelHandlerContext context, ByteBuf in, List<Object> out) {
            if(in.readableBytes() < 11) return;

            in.markReaderIndex();
            int totalFrameLength = in.readInt();
            short magic = in.readShort();

            if(magic != MAGIC_NUMBER) {
                in.clear();
                context.close();
                return;
            }

            if(in.readableBytes() < totalFrameLength - 6) {
                in.resetReaderIndex();
                return;
            }

            byte commandType = in.readByte();
            int keyLen = in.readInt();
            byte[] keyBytes = new byte[keyLen];
            in.readBytes(keyBytes);

            int valueLen = totalFrameLength - 11 - keyLen;
            byte[] valueBytes = new byte[valueLen];
            in.readBytes(valueBytes);

            out.add(new NetworkModels.DatabaseRequest(commandType, new String(keyBytes), valueBytes));
        }
    }

    public static class CustomEncoder extends MessageToByteEncoder<NetworkModels.DatabaseResponse> {
        protected void encode(ChannelHandlerContext context, NetworkModels.DatabaseResponse message, ByteBuf out) {
            int totalFrameLength = 1 + 4 + message.getValue().length;
            out.writeInt(totalFrameLength);
            out.writeByte(message.getStatus());
            out.writeInt(message.getValue().length);
            out.writeBytes(message.getValue());
        }
    }
}

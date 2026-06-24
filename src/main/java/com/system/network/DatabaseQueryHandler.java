package com.system.network;

import com.system.storage.StorageEngine;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;


public class DatabaseQueryHandler extends SimpleChannelInboundHandler<NetworkModels.DatabaseRequest> {
    private final StorageEngine storageEngine;


    public DatabaseQueryHandler(StorageEngine storageEngine) {
        this.storageEngine = storageEngine;
    }

    @Override
    public void channelRead0(ChannelHandlerContext context, NetworkModels.DatabaseRequest request) throws Exception {
        switch(request.getCommandType()) {
            case 1 -> {
                storageEngine.put(request.getKey(), request.getValue());
                context.writeAndFlush(new NetworkModels.DatabaseResponse((byte) 0, new byte[0]));
            }
            case 2 -> {
                byte[] val = storageEngine.get(request.getKey());
                if(val == null) {
                    context.writeAndFlush(new NetworkModels.DatabaseResponse((byte) 1, new byte[0]));
                } else {
                    context.writeAndFlush(new NetworkModels.DatabaseResponse((byte) 0, val));
                }
            }
            case 3 -> {
                storageEngine.delete(request.getKey());
                context.writeAndFlush(new NetworkModels.DatabaseResponse((byte) 0, new byte[0]));
            }
            default -> context.writeAndFlush(new NetworkModels.DatabaseResponse((byte) 0, new byte[0]));
        }
    }
 }

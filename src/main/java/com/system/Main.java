package com.system;

import com.system.network.DatabaseQueryHandler;
import com.system.network.NetworkPipeline;
import com.system.storage.StorageEngine;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import io.netty.util.concurrent.EventExecutorGroup;

public class Main {
    private static final int PORT  = 8080;
    public static void main(String[] args) throws Exception {
        System.out.println("Starting distributed database server...");

//        Storage File Architecture - Phase 1
        String walPath = "./data/active_wal.log";
        StorageEngine storageEngine = new StorageEngine(walPath);
        storageEngine.recoverFromWAL();

//        High Concurrency server
        EventLoopGroup bossGroup = new NioEventLoopGroup(1);
        EventLoopGroup workerGroup = new NioEventLoopGroup();
        final EventExecutorGroup dbGroup = new DefaultEventExecutorGroup(4);

        try {
            ServerBootstrap boot = new ServerBootstrap();
            boot.group(bossGroup, workerGroup).channel(NioServerSocketChannel.class).childHandler(new ChannelInitializer<SocketChannel>() {
                @Override
                public void initChannel(SocketChannel channel) {
                    ChannelPipeline pipeline = channel.pipeline();
                    pipeline.addLast(new NetworkPipeline.CustomDecoder());
                    pipeline.addLast(new NetworkPipeline.CustomEncoder());
                    pipeline.addLast(dbGroup, new DatabaseQueryHandler(storageEngine));
                }
            });

            ChannelFuture future = boot.bind(PORT).sync();
            System.out.println("Network layer successfully operational on port: " + PORT);
            future.channel().closeFuture().sync();
        } finally {
            bossGroup.shutdownGracefully();
            workerGroup.shutdownGracefully();
            dbGroup.shutdownGracefully();
        }
    }
}

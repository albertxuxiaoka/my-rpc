package com.win.myrpc.netty.handler.server;

import com.win.myrpc.netty.codec.MyRpcDecoder;
import com.win.myrpc.netty.codec.MyRpcEncoder;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.socket.SocketChannel;
import io.netty.util.concurrent.EventExecutorGroup;

public class NettyServerInitiator extends ChannelInitializer<SocketChannel> {

    private EventExecutorGroup eventLoopGroup;

    public NettyServerInitiator(EventExecutorGroup eventLoopGroup) {
        this.eventLoopGroup = eventLoopGroup;
    }

    @Override
    protected void initChannel(SocketChannel socketChannel) throws Exception {
        socketChannel.pipeline().addLast("decoder", new MyRpcDecoder());

        socketChannel.pipeline().addLast("encoder", new MyRpcEncoder());

        socketChannel.pipeline().addLast(eventLoopGroup, "handler",new MyNettyServerHandler());
    }
}

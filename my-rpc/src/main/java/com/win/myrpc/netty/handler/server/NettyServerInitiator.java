package com.win.myrpc.netty.handler.server;

import com.win.myrpc.netty.codec.MyRpcDecoder;
import com.win.myrpc.netty.codec.MyRpcEncoder;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.util.concurrent.EventExecutorGroup;

import java.util.concurrent.TimeUnit;

public class NettyServerInitiator extends ChannelInitializer<SocketChannel> {

    private EventExecutorGroup eventLoopGroup;

    public NettyServerInitiator(EventExecutorGroup eventLoopGroup) {
        this.eventLoopGroup = eventLoopGroup;
    }

    @Override
    protected void initChannel(SocketChannel socketChannel) throws Exception {
        //处理心跳，10秒钟 未收到 读请求 关闭客户端连接
        socketChannel.pipeline().addLast(new IdleStateHandler(10, 0, 0, TimeUnit.SECONDS));

        socketChannel.pipeline().addLast("decoder", new MyRpcDecoder());

        socketChannel.pipeline().addLast("encoder", new MyRpcEncoder());

        socketChannel.pipeline().addLast(eventLoopGroup, "handler",new MyNettyServerHandler());
    }
}

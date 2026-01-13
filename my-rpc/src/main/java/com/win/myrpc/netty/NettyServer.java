package com.win.myrpc.netty;

import com.win.myrpc.netty.handler.MyRpcThreadFactory;
import com.win.myrpc.netty.handler.server.NettyServerInitiator;
import com.win.myrpc.server.MyServiceProvider;
import com.win.myrpc.util.RuntimeUtil;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelOption;
import io.netty.channel.DefaultEventLoopGroup;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.logging.LogLevel;
import io.netty.handler.logging.LoggingHandler;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class NettyServer implements MyServer {
    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private MyServiceProvider myServiceProvider;
    private DefaultEventLoopGroup eventLoopGroup;

    private boolean isRunning;

    public NettyServer() {
    }

    public void setMyServiceProvider(MyServiceProvider msServiceProvider) {
        this.myServiceProvider = msServiceProvider;
    }

    public boolean isRunning() {
        return isRunning;
    }

    public void setRunning(boolean running) {
        isRunning = running;
    }

    @Override
    public void run() {
        bossGroup = new NioEventLoopGroup();
        workerGroup = new NioEventLoopGroup();
        try {
            ServerBootstrap bootstrap = new ServerBootstrap();

            eventLoopGroup = new DefaultEventLoopGroup(RuntimeUtil.cpus() * 2, new MyRpcThreadFactory(myServiceProvider));
            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
            // TCP默认开启了 Nagle 算法，该算法的作用是尽可能的发送大数据快，减少网络传输。TCP_NODELAY 参数的作用就是控制是否启用 Nagle 算法。
                    .childOption(ChannelOption.TCP_NODELAY, true)
//                    是否开启底层心跳机制
                    .childOption(ChannelOption.SO_KEEPALIVE, true)
//                    表示用于存放已经完成三次握手，可以建立连接的请求的队列的最大长度，7
                    .childOption(ChannelOption.SO_BACKLOG,1024)
//                    当客户端第一次请求时，才进行初始化
                    .handler(new LoggingHandler(LogLevel.INFO))
                    // 当客户端第一次进行请求的时候才会进行初始化
                    .childHandler(new NettyServerInitiator(eventLoopGroup));
            bootstrap.bind(myServiceProvider.getMyRpcConfig().getProviderPort()).sync().channel();
            isRunning = true;
            Runtime.getRuntime().addShutdownHook(new Thread() {
                @Override
                public void run() {
                    stopNettyServer();
                }
            });
        } catch (InterruptedException e) {
            log.error("occur exception when start server:",e);
        }
    }

    private void stopNettyServer() {
        if (eventLoopGroup != null){
            eventLoopGroup.shutdownGracefully();
        }
        if (bossGroup != null){
            bossGroup.shutdownGracefully();
        }
        if (workerGroup != null){
            workerGroup.shutdownGracefully();
        }
    }

    @Override
    public void stop() {
        stopNettyServer();
    }


}

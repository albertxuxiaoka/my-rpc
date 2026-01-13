package com.win.myrpc.netty;


import com.alibaba.nacos.api.naming.pojo.Instance;
import com.win.myrpc.config.MyRpcConfig;
import com.win.myrpc.constants.CompressTypeEnum;
import com.win.myrpc.constants.MessageTypeEnum;
import com.win.myrpc.constants.SerializationTypeEnum;
import com.win.myrpc.exception.MyRpcException;
import com.win.myrpc.factory.SingletonFactory;
import com.win.myrpc.message.MyMessage;
import com.win.myrpc.message.MyRequest;
import com.win.myrpc.message.MyResponse;
import com.win.myrpc.netty.codec.MyRpcDecoder;
import com.win.myrpc.netty.codec.MyRpcEncoder;
import com.win.myrpc.netty.handler.client.MyNettyClientHandler;
import com.win.myrpc.netty.handler.client.UnprocessedRequests;
import com.win.myrpc.register.nacos.NacosTemplate;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.logging.LogLevel;
import io.netty.handler.logging.LoggingHandler;
import lombok.extern.slf4j.Slf4j;

import java.io.Serial;
import java.net.InetSocketAddress;
import java.util.concurrent.CompletableFuture;

@Slf4j
public class NettyClient implements MyClient {
    private final Bootstrap bootstrap;
    private final EventLoopGroup eventLoopGroup;
    private UnprocessedRequests unprocessedRequests;
    private NacosTemplate nacosTemplate;
    private MyRpcConfig myRpcConfig;

    public void setMyRpcConfig(MyRpcConfig myRpcConfig) {
        this.myRpcConfig = myRpcConfig;
    }

    public NettyClient(){
        this.nacosTemplate = SingletonFactory.getInstance(NacosTemplate.class);
        this.unprocessedRequests = SingletonFactory.getInstance(UnprocessedRequests.class);
        eventLoopGroup = new NioEventLoopGroup();
        bootstrap = new Bootstrap();
        bootstrap.group(eventLoopGroup)
                .channel(NioSocketChannel.class)
                .handler(new LoggingHandler(LogLevel.INFO))
                //超时时间设置
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS,5000)
                .handler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) throws Exception {
                        ch.pipeline ().addLast ( "decoder",new MyRpcDecoder() );
                        ch.pipeline ().addLast ( "encoder",new MyRpcEncoder());
                        ch.pipeline ().addLast ( "handler",new MyNettyClientHandler() );

                    }
                });
    }

    public Object sendRequest(MyRequest myRequest, String host, int port) {
        //发送数据
        //1. 连接netty服务，获取channel
//        InetSocketAddress inetSocketAddress = new InetSocketAddress(host, port);
        //通过注册中心获取主机和端口
        String serviceName = myRequest.getInterfaceName() + myRequest.getVersion();
        Instance oneHealthyInstance = null;
        try {
            oneHealthyInstance = nacosTemplate.getOneHealthyDefaultGroupInstanceByCluster(myRpcConfig.getNacosCluster(), serviceName);
        } catch (Exception e) {
            throw new MyRpcException("没有获取到可用的服务提供者");
        }

        InetSocketAddress inetSocketAddress = new InetSocketAddress(oneHealthyInstance.getIp(), oneHealthyInstance.getPort());
        //连接
        CompletableFuture<Channel> completableFuture = new CompletableFuture<>();

        bootstrap.connect(inetSocketAddress).addListener(new ChannelFutureListener() {
            @Override
            public void operationComplete(ChannelFuture future) throws Exception {
                if (future.isSuccess()){
                    //代表连接成功，将channel放入任务中
                    completableFuture.complete(future.channel());
                }else {
                    throw new MyRpcException("连接服务器失败");
                }
            }
        });
        //结果获取的任务
        CompletableFuture<MyResponse<Object>> resultFuture = new CompletableFuture<>();
        try {
            Channel channel = completableFuture.get();

            if (channel.isActive()){
                //将任务 存起来，和请求id对应，便于后续读取到数据后，可以根据请求id，将任务标识完成
                unprocessedRequests.put(myRequest.getRequestId(),resultFuture);
                //构建发送的数据
                MyMessage myMessage = MyMessage.builder()
                        .messageType(MessageTypeEnum.REQUEST.getCode())
                        .codec(SerializationTypeEnum.PROTO_STUFF.getCode())
                        .compress(CompressTypeEnum.GZIP.getCode())
                        .data(myRequest)
                        .build();
                //请求,并添加监听
                channel.writeAndFlush(myMessage).addListener(new ChannelFutureListener() {
                    @Override
                    public void operationComplete(ChannelFuture future) throws Exception {
                        if (future.isSuccess()){
                            //任务完成
                            log.info("发送数据成功:{}",myMessage);
                        }else{
                            //发送数据失败
                            future.channel().close();
                            //任务标识为完成 有异常
                            resultFuture.completeExceptionally(future.cause());
                            log.info("发送数据失败:",future.cause());
                        }
                    }
                });

            }

        } catch (Exception e) {
            throw new MyRpcException("获取Channel失败",e);
        }

        return resultFuture;
    }
}

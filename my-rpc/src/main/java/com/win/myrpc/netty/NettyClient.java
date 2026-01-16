package com.win.myrpc.netty;


import com.alibaba.nacos.api.naming.pojo.Instance;
import com.win.myrpc.balance.LoadBalance;
import com.win.myrpc.config.MyRpcConfig;
import com.win.myrpc.constants.CompressTypeEnum;
import com.win.myrpc.constants.MessageTypeEnum;
import com.win.myrpc.constants.MyRpcConstants;
import com.win.myrpc.constants.SerializationTypeEnum;
import com.win.myrpc.exception.MyRpcException;
import com.win.myrpc.factory.SingletonFactory;
import com.win.myrpc.message.MyMessage;
import com.win.myrpc.message.MyRequest;
import com.win.myrpc.message.MyResponse;
import com.win.myrpc.netty.codec.MyRpcDecoder;
import com.win.myrpc.netty.codec.MyRpcEncoder;
import com.win.myrpc.netty.handler.client.ChannelCache;
import com.win.myrpc.netty.handler.client.MyNettyClientHandler;
import com.win.myrpc.netty.handler.client.UnprocessedRequests;
import com.win.myrpc.netty.handler.idle.ConnectionWatchdog;
import com.win.myrpc.netty.timer.UpdateNacosServiceTask;
import com.win.myrpc.register.nacos.NacosTemplate;
import com.win.myrpc.util.SPIUtil;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.util.HashedWheelTimer;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.net.InetSocketAddress;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.TimeUnit;

@Slf4j
public class NettyClient implements MyClient {
    private final Bootstrap bootstrap;
    private final EventLoopGroup eventLoopGroup;
    private UnprocessedRequests unprocessedRequests;
    private NacosTemplate nacosTemplate;
    private MyRpcConfig myRpcConfig;
    //读快 写慢 不适用于存取大量数据  并且写多的场景
    private static final Map<String, Set<String>> SERVICES = new ConcurrentHashMap<>();
    protected final HashedWheelTimer timer = new HashedWheelTimer();
    private final ChannelCache channelCache;
    private final LoadBalance loadBalance;
    protected HashedWheelTimer serviceTimer;

    public void setMyRpcConfig(MyRpcConfig myRpcConfig) {
        this.myRpcConfig = myRpcConfig;
    }

    public NettyClient(){
//        初始化注入字段
        this.loadBalance = SPIUtil.loadBalance(MyRpcConstants.ROUND_ROBIN_LOAD_BALANCE);
        this.nacosTemplate = SingletonFactory.getInstance(NacosTemplate.class);
        this.unprocessedRequests = SingletonFactory.getInstance(UnprocessedRequests.class);
        this.channelCache = SingletonFactory.getInstance(ChannelCache.class);
        eventLoopGroup = new NioEventLoopGroup();
        bootstrap = new Bootstrap();
//        启动服务器，但是取消handler，而是用监听狗监听
        bootstrap.group(eventLoopGroup)
                .channel(NioSocketChannel.class)
//                .handler(new LoggingHandler(LogLevel.INFO)),
                //超时时间设置
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS,5000);
//                .handler(new ChannelInitializer<SocketChannel>() {
//                    @Override
//                    protected void initChannel(SocketChannel ch) throws Exception {
//                        ch.pipeline().addLast(new IdleStateHandler(0, 3, 0, TimeUnit.SECONDS));
//                        ch.pipeline ().addLast ( "decoder",new MyRpcDecoder() );
//                        ch.pipeline ().addLast ( "encoder",new MyRpcEncoder());
//                        ch.pipeline ().addLast ( "handler",new MyNettyClientHandler() );
//
//                    }
//                });
    }

    public Object sendRequest(MyRequest myRequest, String host, int port) {

        String serviceName = myRequest.getInterfaceName() + myRequest.getVersion();
        if (!SERVICES.containsKey(serviceName)){
            SERVICES.put(serviceName,new CopyOnWriteArraySet<>());
        }
        Set<String> serviceInstances = SERVICES.get(serviceName);
//        触发启动定时任务,定时刷新service服务实例
        if (serviceTimer == null){
            serviceTimer = new HashedWheelTimer();
            serviceTimer.newTimeout(new UpdateNacosServiceTask(myRequest,myRpcConfig, serviceInstances),10,TimeUnit.SECONDS);
        }


        InetSocketAddress inetSocketAddress = null;
//        通过缓存获取一个随机的服务器
        if (!serviceInstances.isEmpty()){
            //使用loadbalance算法获取一个
            inetSocketAddress = loadBalance.loadBalance(serviceInstances);
            if (inetSocketAddress != null){
                log.info("走了缓存的服务提供者地址，省去了连接nacos的过程...");
            }
        }

        //通过注册中心获取主机和端口
        if (inetSocketAddress == null){
            Instance oneHealthyInstance = null;
            try {
                //根据组 进行获取健康实例，服务提供方和消费方 不在一个组内 无法获取实例
                oneHealthyInstance = nacosTemplate.getOneHealthyDefaultGroupInstanceByCluster(myRpcConfig.getNacosCluster(), serviceName);
            } catch (Exception e) {
                throw new MyRpcException("没有获取到可用的服务提供者");
            }
            //从nacos获取实例后，将其缓存起来
            serviceInstances.add(oneHealthyInstance.getIp()+":"+oneHealthyInstance.getPort());
            //
            inetSocketAddress = new InetSocketAddress(oneHealthyInstance.getIp(), oneHealthyInstance.getPort());
        }

//创建监听狗，监听保护这段连接
        final ConnectionWatchdog watchdog = new ConnectionWatchdog(bootstrap, timer, inetSocketAddress, true) {
//          重写clear方法
            @Override
            public void clear(InetSocketAddress ia) {
                String address = ia.getHostString() + ":" + ia.getPort();
                // 👇 只从当前服务的缓存中移除
                if (serviceInstances != null) {
                    serviceInstances.remove(address);
                    log.info("Watchdog: 从服务 [{}] 中移除实例 {}", serviceName, address);
                }
                channelCache.remove(ia);
                log.info("链路检测狗 触发: 删除provider服务缓存成功...");
            }
//          给监听狗返回一系列需要的handler
            public ChannelHandler[] handlers() {
                return new ChannelHandler[] {
                        this,
                        new IdleStateHandler(0, 3, 0, TimeUnit.SECONDS),
                        new MyRpcDecoder(),
                        new MyRpcEncoder(),
                        new MyNettyClientHandler()
                };
            }
        };

//        Watchdog 被加入 Pipeline，因此能监听 channelInactive 事件！
        bootstrap.handler(new ChannelInitializer<SocketChannel>() {
            @Override
            protected void initChannel(SocketChannel ch) throws Exception {
                ch.pipeline().addLast(watchdog.handlers());
            }
        });

        //准备连接
        CompletableFuture<Channel> completableFuture = new CompletableFuture<>();
        //结果获取的任务
        CompletableFuture<MyResponse<Object>> resultFuture = new CompletableFuture<>();
        try {
//            从channelCache中获取一个channel
            Channel channel = getChannel(serviceInstances, inetSocketAddress,completableFuture);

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
                //发送请求,并添加监听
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

    private Channel getChannel(Set<String> serviceInstances, InetSocketAddress inetSocketAddress, CompletableFuture<Channel> completableFuture) {
        Channel channel = channelCache.get(inetSocketAddress);
        if (channel == null){
            channel = doConnect(serviceInstances, inetSocketAddress,completableFuture);
            channelCache.set(inetSocketAddress,channel);
        }
        return channel;
    }

    @SneakyThrows
    private Channel doConnect(Set<String> serviceInstances, InetSocketAddress inetSocketAddress, CompletableFuture<Channel> completableFuture) {

        bootstrap.connect(inetSocketAddress).addListener(new ChannelFutureListener() {
            @Override
            public void operationComplete(ChannelFuture future) throws Exception {
                if (future.isSuccess()){
                    //代表连接成功，将channel放入任务中
                    completableFuture.complete(future.channel());
                }else {
                    //连接失败 从 缓存中 去除
                    serviceInstances.remove(inetSocketAddress.getHostName()+":"+inetSocketAddress.getPort());
                    log.info("删除provider服务缓存成功...");
                    completableFuture.completeExceptionally(future.cause());
                    throw new MyRpcException("连接服务器失败");
                }
            }
        });

        return completableFuture.get();
    }
}

package com.win.myrpc.server;

import com.alibaba.nacos.api.naming.pojo.Instance;
import com.win.myrpc.annotation.MyService;
import com.win.myrpc.config.MyRpcConfig;
import com.win.myrpc.factory.SingletonFactory;
import com.win.myrpc.netty.NettyServer;
import com.win.myrpc.register.nacos.NacosTemplate;
import lombok.extern.slf4j.Slf4j;

import java.net.InetAddress;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

@Slf4j
public class MyServiceProvider {

    private final Map<String, Object> serviceMap;
    private NacosTemplate nacosTemplate;
    private MyRpcConfig myRpcConfig;


    public MyServiceProvider() {
        this.serviceMap = new ConcurrentHashMap<>(); //保证线程同步
        this.nacosTemplate = SingletonFactory.getInstance(NacosTemplate.class);
    }

    public MyRpcConfig getMyRpcConfig() {
        return myRpcConfig;
    }

    public void init(MyRpcConfig myRpcConfig) {
        this.myRpcConfig = myRpcConfig;
        nacosTemplate.init(myRpcConfig.getNacosHost(),myRpcConfig.getNacosPort());
    }


    public void publishService(MyService myService, Object beanService) {
        registerService(myService, beanService);
//        当检测到有服务发布的注解，启动NettyServer
        NettyServer nettyServer = SingletonFactory.getInstance(NettyServer.class);
        nettyServer.setMyServiceProvider(this);
        if (!nettyServer.isRunning()) {
            nettyServer.run();
        }

    }

//    private void registerService(MyService myService, Object beanService) {
////        Service要进行注册的话，需要先创建一个map进行存储
//        String beanName = beanService.getClass().getInterfaces()[0].getName() + myService.version();
//        serviceMap.put(beanName, beanService);
//        log.info("发现服务{}并且注册", beanName);
//    }

    private void registerService(MyService myService, Object service) {
        //service要进行注册, 先创建一个map进行存储
        String serviceName = service.getClass().getInterfaces()[0].getCanonicalName()+myService.version();
        serviceMap.put(serviceName,service);
        //将服务注册到nacos上
        try {
            Instance instance = new Instance();
            instance.setPort(myRpcConfig.getProviderPort());
            instance.setIp(InetAddress.getLocalHost().getHostAddress());
            instance.setClusterName(myRpcConfig.getNacosCluster());
            instance.setServiceName(serviceName);
            nacosTemplate.registerServer(instance);
        } catch (Exception e) {
            log.error("nacos 注册服务失败:",e);
        }
        log.info("发现服务{}并注册",serviceName);
    }


    public Object getService(String serviceName) {
        return serviceMap.get(serviceName);
    }
}

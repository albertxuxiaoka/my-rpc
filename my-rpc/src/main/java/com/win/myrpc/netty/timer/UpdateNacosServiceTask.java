package com.win.myrpc.netty.timer;

import com.alibaba.nacos.api.naming.pojo.Instance;
import com.win.myrpc.config.MyRpcConfig;
import com.win.myrpc.factory.SingletonFactory;
import com.win.myrpc.message.MyRequest;
import com.win.myrpc.register.nacos.NacosTemplate;
import io.netty.util.Timeout;
import io.netty.util.TimerTask;
import lombok.extern.slf4j.Slf4j;

import java.util.Set;
import java.util.concurrent.TimeUnit;

@Slf4j
public class UpdateNacosServiceTask implements TimerTask {
    private NacosTemplate nacosTemplate;
    private MyRpcConfig myRpcConfig;
    private MyRequest myRequest;
    private Set<String> services;
    public UpdateNacosServiceTask(MyRequest myRequest, MyRpcConfig myRpcConfig, Set<String> services){
        this.services = services;
        this.myRequest = myRequest;
        this.myRpcConfig = myRpcConfig;
        this.nacosTemplate = SingletonFactory.getInstance(NacosTemplate.class);
    }

    @Override
    public void run(Timeout timeout) throws Exception {
        String serviceName = myRequest.getInterfaceName()+myRequest.getVersion();
        Instance oneHealthyInstance = nacosTemplate.getOneHealthyDefaultGroupInstanceByCluster(myRpcConfig.getNacosCluster(),serviceName );
        services.add(oneHealthyInstance.getIp()+":"+oneHealthyInstance.getPort());
        log.info("update nacos service to "+serviceName);
        //执行完，继续任务
        timeout.timer().newTimeout(timeout.task(),10, TimeUnit.SECONDS);
    }
}


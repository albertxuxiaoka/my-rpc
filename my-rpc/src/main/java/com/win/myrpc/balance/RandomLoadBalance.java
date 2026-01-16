package com.win.myrpc.balance;

import com.alibaba.nacos.common.utils.RandomUtils;
import lombok.extern.slf4j.Slf4j;

import java.net.InetSocketAddress;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
//随机算法的负载均衡实现类
@Slf4j
public class RandomLoadBalance implements LoadBalance {

    @Override
    public String name() {
        return "random";
    }

    @Override
    public InetSocketAddress loadBalance(Set<String> services) {
        if (services.size() <= 0){
            return null;
        }
        int nextInt = RandomUtils.nextInt(0, services.size() - 1);
        Optional<String> optional = services.stream().skip(nextInt).findFirst();
        if (optional.isPresent()){
            String ipAndPort = optional.get();
            String[] split = ipAndPort.split(":");
            log.info("应用了随机算法负载均衡器...");
            return new InetSocketAddress(split[0],Integer.parseInt(split[1]));
        }
        return null;
    }

}

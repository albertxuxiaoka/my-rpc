package com.win.myrpc.util;


import com.win.myrpc.balance.LoadBalance;
import com.win.myrpc.exception.MyRpcException;

import java.util.ServiceLoader;

public class SPIUtil {

    public static LoadBalance loadBalance(String name) {
        ServiceLoader<LoadBalance> load = ServiceLoader.load(LoadBalance.class);
        for (LoadBalance loadBalance : load) {
            if (loadBalance.name().equals(name)) {
                return loadBalance;
            }
        }
        throw new MyRpcException("无对应的负载均衡器");
    }

}

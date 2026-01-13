package com.win.myrpc.netty.handler;

import com.win.myrpc.server.MyServiceProvider;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

public class MyRpcThreadFactory implements ThreadFactory {

    private MyServiceProvider myServiceProvider;

    private static final AtomicInteger poolNumber = new AtomicInteger(1);
    private final AtomicInteger threadNumber = new AtomicInteger(1);

    private final String namePrefix;//这个是后面创建newThread时的前缀，与ThreadGroup保持一致


    private final ThreadGroup group;

    public MyRpcThreadFactory(MyServiceProvider myServiceProvider) {
        this.myServiceProvider = myServiceProvider;
        int poolId = poolNumber.getAndIncrement();
        group = new ThreadGroup("MyRpcThreadFactory-" + poolId);
        this.namePrefix = "my-rpc-" + poolId + "-thread-";
    }

    //创建的线程以“N-thread-M”命名，N是该工厂的序号，M是线程号
    public Thread newThread(Runnable runnable) {
        Thread t = new Thread(group, runnable,
                namePrefix + threadNumber.getAndIncrement(), 0);
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY);
        return t;
    }
}

package com.win.myrpc.netty.handler.server;



import com.win.myrpc.exception.MyRpcException;
import com.win.myrpc.factory.SingletonFactory;
import com.win.myrpc.message.MyRequest;
import com.win.myrpc.server.MyServiceProvider;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public class MyRequestHandler {

    private MyServiceProvider serviceProvider;

    public MyRequestHandler(){
        this.serviceProvider = SingletonFactory.getInstance(MyServiceProvider.class);
    }

    public  Object handler(MyRequest myRequest){
        String interfaceName = myRequest.getInterfaceName();
        String version = myRequest.getVersion();
        String serviceName = interfaceName + version;
        Object service = serviceProvider.getService(serviceName);
        try {
            Method method = service.getClass().getMethod(myRequest.getMethodName(), myRequest.getParamTypes());
            Object invoke = method.invoke(service, myRequest.getParameters());
            return invoke;
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
            throw new MyRpcException("服务调用出现问题:"+e.getMessage(),e);
        }
    }
}

package com.win.myrpc.spring;

import com.win.myrpc.annotation.MyReference;
import com.win.myrpc.annotation.MyService;
import com.win.myrpc.factory.SingletonFactory;
import com.win.myrpc.netty.NettyClient;
import com.win.myrpc.proxy.MyRpcClientProxy;
import com.win.myrpc.server.MyServiceProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Field;

@Slf4j
public class MyRpcSpringBeanPostProcessor implements BeanPostProcessor {

    private MyServiceProvider myServiceProvider;
    private NettyClient nettyClient;

    public MyRpcSpringBeanPostProcessor() {
        this.myServiceProvider = SingletonFactory.getInstance(MyServiceProvider.class);
        //创建netty客户端
        nettyClient = SingletonFactory.getInstance(NettyClient.class);
    }

//    在bean初始化方法前被调用
    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
        return bean;
    }

//    在bean初始化方法调用后被调用
    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
//        先判断传入的bean上是否加入了MyService注解

        if (bean.getClass().getAnnotation(MyService.class) != null) {
            MyService myService = bean.getClass().getAnnotation(MyService.class);
//            log.info("MyService found: {}", myService);
//        如果有，则将其发布为服务
            myServiceProvider.publishService(myService, bean);
        }
//        然后判断bean里面的字段是否加入MyReference注解
//        如果有，则将其识别并生成代理实现嘞，发起发起网络请求
        Class<?> beanClass = bean.getClass();
        Field[] fields = beanClass.getDeclaredFields();
        for (Field field : fields) {
            MyReference referenceAnnotation = field.getAnnotation(MyReference.class);
            if (referenceAnnotation != null) {
                log.info("MyReference annotation found {}", field.getName());
//              识别代理类，调用方法时，会出发invoke方法，然后代理会接管，实现网络调用
                MyRpcClientProxy myRpcClientProxy = new MyRpcClientProxy(referenceAnnotation,nettyClient); //创建一个 调用处理器（InvocationHandler），负责在 invoke() 中实现真正的 RPC 逻辑。
                Object proxy = myRpcClientProxy.getProxy(field.getType()); //使用 JDK 动态代理，基于接口类型生成代理对象，并将上面的处理器绑定到该代理上。
//              记得要set isAccessible为true,不然代理获取不了里面的字段内容
                ReflectionUtils.makeAccessible(field);
                try {
                    field.set(bean,proxy);
                } catch (IllegalAccessException e) {
                    throw new RuntimeException(e);
                }
            }
        }
        return bean;





    }
}

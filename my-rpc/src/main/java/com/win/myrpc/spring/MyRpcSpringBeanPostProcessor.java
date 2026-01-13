package com.win.myrpc.spring;

import com.win.myrpc.annotation.EnableRpc;
import com.win.myrpc.annotation.MyReference;
import com.win.myrpc.annotation.MyService;
import com.win.myrpc.config.MyRpcConfig;
import com.win.myrpc.factory.SingletonFactory;
import com.win.myrpc.netty.NettyClient;
import com.win.myrpc.proxy.MyRpcClientProxy;
import com.win.myrpc.register.nacos.NacosTemplate;
import com.win.myrpc.server.MyServiceProvider;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Slf4j
public class MyRpcSpringBeanPostProcessor implements BeanPostProcessor, BeanFactoryPostProcessor {

    private MyServiceProvider myServiceProvider;
    private NettyClient nettyClient;
    private MyRpcConfig myRpcConfig;
    private NacosTemplate nacosTemplate;

    public MyRpcSpringBeanPostProcessor() {
        this.myServiceProvider = SingletonFactory.getInstance(MyServiceProvider.class);
        //创建netty客户端
        nettyClient = SingletonFactory.getInstance(NettyClient.class);
        nacosTemplate = SingletonFactory.getInstance(NacosTemplate.class);
    }

    ////bean初始化方法前被调用
    @SneakyThrows
    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
        EnableRpc enableRpc = bean.getClass().getAnnotation(EnableRpc.class);
        if (enableRpc != null){
            if (myRpcConfig == null){
                log.info("EnableRpc会先于所有的bean初始化之前执行，在这里我们进行配置的加载");
                myRpcConfig = new MyRpcConfig();
                myRpcConfig.setNacosCluster(enableRpc.nacosCluster());
                myRpcConfig.setNacosHost(enableRpc.nacosHost());
                myRpcConfig.setNacosPort(enableRpc.nacosPort());
                myRpcConfig.setProviderPort(enableRpc.serverPort());
                myServiceProvider.init(myRpcConfig);
            }
        }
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
                nettyClient.setMyRpcConfig(myRpcConfig);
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

    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) throws BeansException {
        if (beanFactory instanceof BeanDefinitionRegistry) {
            try {
                // init scanner
                Class<?> scannerClass = ClassUtils.forName ( "org.springframework.context.annotation.ClassPathBeanDefinitionScanner",
                        MyRpcSpringBeanPostProcessor.class.getClassLoader () );
                Object scanner = scannerClass.getConstructor ( new Class<?>[]{BeanDefinitionRegistry.class, boolean.class} )
                        .newInstance ( new Object[]{(BeanDefinitionRegistry) beanFactory, true} );
                // add filter
                Class<?> filterClass = ClassUtils.forName ( "org.springframework.core.type.filter.AnnotationTypeFilter",
                        MyRpcSpringBeanPostProcessor.class.getClassLoader () );
                Object filter = filterClass.getConstructor ( Class.class ).newInstance ( EnableRpc.class );
                Method addIncludeFilter = scannerClass.getMethod ( "addIncludeFilter",
                        ClassUtils.forName ( "org.springframework.core.type.filter.TypeFilter", MyRpcSpringBeanPostProcessor.class.getClassLoader () ) );
                addIncludeFilter.invoke ( scanner, filter );
                // scan packages
                Method scan = scannerClass.getMethod ( "scan", new Class<?>[]{String[].class} );
                scan.invoke ( scanner, new Object[]{"com.myzlu.rpc.annontation"} );
            } catch (Throwable e) {
                // spring 2.0
            }
        }
    }
}

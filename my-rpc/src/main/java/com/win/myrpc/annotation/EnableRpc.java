package com.win.myrpc.annotation;

import com.win.myrpc.spring.MyRpcSpringBeanPostProcessor;
import org.springframework.context.annotation.Import;

import java.lang.annotation.*;

@Inherited
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE})
@Import({MyRpcSpringBeanPostProcessor.class})
public @interface EnableRpc {
    //nacos主机名
    String nacosHost() default "localhost";
    //nacos端口号
    int nacosPort() default 8848;

    //nacos组，同一个组内 互通，并且组成集群
    String nacosCluster() default "my-rpc-group";

    //server服务端口，netty的端口
    int serverPort() default 12345;


}

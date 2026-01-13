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
//    String basePackage();


}

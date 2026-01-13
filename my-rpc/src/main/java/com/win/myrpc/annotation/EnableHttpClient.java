package com.win.myrpc.annotation;

import com.win.myrpc.bean.MyBeanDefinitionRegistry;
import org.springframework.context.annotation.Import;

import java.lang.annotation.*;

@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
@Import({MyBeanDefinitionRegistry.class})
//在application上需要这个注解，于是spring会找进来，找进来后又看到了需要import MyBeanDefinitionRegistery ，于是进入该类
public @interface EnableHttpClient {

    String basePackage();
}
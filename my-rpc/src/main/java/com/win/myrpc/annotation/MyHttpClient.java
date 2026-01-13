package com.win.myrpc.annotation;

import java.lang.annotation.*;

//可用于类上
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
public @interface MyHttpClient {
    String value(); //用来命名Bean的
}

package com.win.myrpc.annotation;

import java.lang.annotation.*;

import java.lang.annotation.*;
//可用于构造方法和字段上
@Target({ElementType.CONSTRUCTOR,ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
public @interface MyReference {

    String host() default "";

    int port() default 0;

    String version() default "1.0";
}

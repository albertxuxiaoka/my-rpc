package com.win.myrpc.annotation;

import java.lang.annotation.*;

//可用于方法上
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
public @interface MyMapping {

    String api() default "";

    String url() default "";
}

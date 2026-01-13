package com.win.rpc.consumer.config;

import com.win.myrpc.annotation.EnableHttpClient;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableHttpClient(basePackage = "com.win.rpc.consumer.myfeign")
public class MyRpcConfig {


}

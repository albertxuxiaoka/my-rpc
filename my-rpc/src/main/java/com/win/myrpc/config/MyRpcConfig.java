package com.win.myrpc.config;

import lombok.Data;

@Data
public class MyRpcConfig {

    private String nacosHost = "localhost";

    private int nacosPort = 8848;

    private int providerPort = 12345;
    /**
     * 同一个组内 互通，并组成集群
     */
    private String nacosCluster = "my-rpc-group";
}
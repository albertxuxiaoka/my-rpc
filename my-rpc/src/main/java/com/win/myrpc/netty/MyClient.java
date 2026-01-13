package com.win.myrpc.netty;

import com.win.myrpc.message.MyRequest;

public interface MyClient {

    /**
     * 发送请求，并接收数据
     * @param myRequest
     * @param host
     * @param port
     * @return
     */
    Object sendRequest(MyRequest myRequest, String host, int port);
}
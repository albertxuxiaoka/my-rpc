package com.win.myrpc.netty.handler.idle;

import java.net.InetSocketAddress;

public interface CacheClearHandler {

    /**
     * 清理缓存
     */
    void clear(InetSocketAddress inetSocketAddress);
}

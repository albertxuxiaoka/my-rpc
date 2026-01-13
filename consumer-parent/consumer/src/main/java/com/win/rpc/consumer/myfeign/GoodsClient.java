package com.win.rpc.consumer.myfeign;

import com.win.myrpc.annotation.MyHttpClient;
import com.win.myrpc.annotation.MyMapping;
import com.win.rpc.consumer.model.Goods;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.PathVariable;

@MyHttpClient(value = "goodsHttpClient")
public interface GoodsClient {

    @MyMapping(url = "http://localhost:7777", api = "/provider/goods/{id}")
    Goods findGoods(@PathVariable Long id);
}

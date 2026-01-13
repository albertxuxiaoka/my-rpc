package com.win.rpc.provider.service;

import com.win.myrpc.annotation.MyService;
import com.win.rpc.provider.service.model.Goods;

import java.io.Serial;

@MyService
public interface GoodsService {

    /**
     * 根据商品id 查询商品
     * @param id
     * @return
     */
    Goods findGoods(Long id);
}

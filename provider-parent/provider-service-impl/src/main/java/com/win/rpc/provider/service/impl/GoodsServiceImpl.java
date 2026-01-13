package com.win.rpc.provider.service.impl;


import com.win.myrpc.annotation.MyService;
import com.win.rpc.provider.service.GoodsService;
import com.win.rpc.provider.service.model.Goods;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@MyService
public class GoodsServiceImpl implements GoodsService {

    public Goods findGoods(Long id) {
        return new Goods(id,"服务提供方商品", BigDecimal.valueOf(100));
    }
}

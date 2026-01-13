package com.win.rpc.provider.controller;


import com.win.rpc.provider.service.GoodsService;
import com.win.rpc.provider.service.model.Goods;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/provider")
public class GoodsController {


    @Autowired
    private GoodsService goodsService;

    @GetMapping("/goods/{id}")
    public Goods goods(@PathVariable Long id) {
        return goodsService.findGoods(id);
    }

    @GetMapping("/test")
    public String test() {
        return "123666";
    }

}

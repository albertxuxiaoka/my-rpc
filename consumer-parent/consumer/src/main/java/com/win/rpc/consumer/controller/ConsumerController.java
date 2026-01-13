package com.win.rpc.consumer.controller;

import com.win.myrpc.annotation.MyReference;

import com.win.rpc.provider.service.GoodsService;
import com.win.rpc.provider.service.model.Goods;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/consumer")
public class ConsumerController {

    @MyReference
    private GoodsService goodsService;

    @GetMapping("/goods/{id}")
    public Goods goods(@PathVariable Long id) {
        return goodsService.findGoods(id);
    }


//    @Autowired
//    private GoodsClient goodsClient;
//
//    @GetMapping("/goods/{id}")
//    public Goods goods(@PathVariable Long id) {
//        return goodsClient.findGoods(id);
//    }

//    @Autowired
//    private RestTemplate restTemplate;
//    @GetMapping("/find/{id}")
//    public Goods find(@PathVariable Long id){
//
//        ResponseEntity<Goods> forEntity = restTemplate.getForEntity("http://localhost:7777/provider/goods/" + id, Goods.class);
//        if (forEntity.getStatusCode().is2xxSuccessful()){
//            return forEntity.getBody();
//        }
//        return null;
//    }



}

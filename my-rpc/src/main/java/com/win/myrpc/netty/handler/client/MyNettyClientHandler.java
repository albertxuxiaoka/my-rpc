package com.win.myrpc.netty.handler.client;

import com.win.myrpc.constants.MessageTypeEnum;
import com.win.myrpc.factory.SingletonFactory;
import com.win.myrpc.message.MyMessage;
import com.win.myrpc.message.MyResponse;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.util.ReferenceCountUtil;

public class MyNettyClientHandler extends ChannelInboundHandlerAdapter {

    private  UnprocessedRequests unprocessedRequests;

    public MyNettyClientHandler(){
        this.unprocessedRequests = SingletonFactory.getInstance(UnprocessedRequests.class);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object myg) throws Exception {
        try {
            if (myg instanceof MyMessage){
                MyMessage myMessage = (MyMessage) myg;
                byte messageType = myMessage.getMessageType();
                //读取数据 如果是response的消息类型，拿到数据，标识为完成
                if (messageType == MessageTypeEnum.RESPONSE.getCode()){
                    MyResponse<Object> data = (MyResponse<Object>) myMessage.getData();
                    unprocessedRequests.complete(data);
                }
            }
        }finally {
            //释放ByteBuf 避免内存泄露
            ReferenceCountUtil.release(myg);
        }

    }
}

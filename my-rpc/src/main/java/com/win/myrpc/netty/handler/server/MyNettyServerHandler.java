package com.win.myrpc.netty.handler.server;


import com.win.myrpc.constants.MessageTypeEnum;
import com.win.myrpc.constants.MyRpcConstants;
import com.win.myrpc.exception.MyRpcException;
import com.win.myrpc.factory.SingletonFactory;
import com.win.myrpc.message.MyMessage;
import com.win.myrpc.message.MyRequest;
import com.win.myrpc.message.MyResponse;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import io.netty.util.ReferenceCountUtil;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MyNettyServerHandler extends ChannelInboundHandlerAdapter {
    private MyRequestHandler requestHandler;

    public MyNettyServerHandler(){
        this.requestHandler = SingletonFactory.getInstance(MyRequestHandler.class);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object myg) {
        try {
            //这里 接收到 请求的信息，然后根据请求，找到对应的服务提供者，调用，获取结果，然后返回
            //消费方 会启动一个 客户端，用户接收返回的数据
            if (myg instanceof MyMessage){
                MyMessage myMessage = (MyMessage) myg;
                byte messageType = myMessage.getMessageType();
                if (messageType == MessageTypeEnum.HEARTBEAT_PING.getCode()){
                    //心跳包 返回PONG
                    myMessage.setMessageType(MessageTypeEnum.HEARTBEAT_PONG.getCode());
                    myMessage.setData(MessageTypeEnum.HEARTBEAT_PONG.getName());
//                    log.info("服务端收到心跳数据，并处理完成{}:", myMessage);
                    //写完数据 但不关闭通道
                    ctx.writeAndFlush(myMessage);
                    return;
                }else {
                    if (myMessage.getData() instanceof MyRequest) {
                        //客户端请求
                        MyRequest myRequest = (MyRequest) myMessage.getData();
                        Object handler = requestHandler.handler(myRequest);
                        myMessage.setMessageType(MessageTypeEnum.RESPONSE.getCode());
                        if (ctx.channel().isActive() && ctx.channel().isWritable()) {
                            MyResponse<Object> myResponse = MyResponse.success(handler, myRequest.getRequestId());
                            myMessage.setData(myResponse);
                        } else {
                            MyResponse<Object> myResponse = MyResponse.fail("net fail");
                            myMessage.setData(myResponse);
                        }
                        log.info("服务端收到数据，并处理完成{}:", myMessage);
                    }
                    //写完数据 暂时不关闭通道
                    ctx.writeAndFlush(myMessage);
//                    ctx.writeAndFlush(myMessage).addListener(ChannelFutureListener.CLOSE);
                }

            }
        }catch (Exception e){
            throw new MyRpcException("数据读取异常",e);
        }finally {
            //释放 以防内存泄露
            ReferenceCountUtil.release(myg);
        }
    }

    /**
     * 如果10s没有读请求，不进行 处理，以免连接过多，每个都回复 会造成网络压力
     * @param ctx
     * @param evt
     * @throws Exception
     */
    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            IdleState state = ((IdleStateEvent) evt).state();
            if (state == IdleState.READER_IDLE) {
                log.info("客户端10s 未发送读请求，判定失效，进行关闭");
                ctx.close();
            }
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        super.exceptionCaught(ctx, cause);
        //出现异常 关闭连接
        ctx.close();
    }

//    @Override
//    public void channelReadComplete(ChannelHandlerContext ctx) throws Exception {
//        super.channelReadComplete(ctx);
//    }
}

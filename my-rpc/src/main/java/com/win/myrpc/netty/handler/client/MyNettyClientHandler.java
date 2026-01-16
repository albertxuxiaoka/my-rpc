package com.win.myrpc.netty.handler.client;

import com.win.myrpc.constants.CompressTypeEnum;
import com.win.myrpc.constants.MessageTypeEnum;
import com.win.myrpc.constants.MyRpcConstants;
import com.win.myrpc.constants.SerializationTypeEnum;
import com.win.myrpc.factory.SingletonFactory;
import com.win.myrpc.message.MyMessage;
import com.win.myrpc.message.MyResponse;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import io.netty.util.ReferenceCountUtil;
import lombok.extern.slf4j.Slf4j;

@Slf4j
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
                }// 👇 新增：处理心跳响应（PONG）
                else if (messageType == MessageTypeEnum.HEARTBEAT_PONG.getCode()) {
                    // 可选：记录日志，表示收到心跳回复
                    log.debug("Received PONG from server: {}", ctx.channel().remoteAddress());
                    // 无需调用 unprocessedRequests，心跳无 requestId
                }
            }
        }finally {
            //释放ByteBuf 避免内存泄露
            ReferenceCountUtil.release(myg);
        }

    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            IdleState state = ((IdleStateEvent) evt).state();
            if (state == IdleState.WRITER_IDLE) {
//                log.info("3s未收到写请求，发起心跳,地址：{}", ctx.channel().remoteAddress());
                MyMessage rpcMessage = new MyMessage();
                rpcMessage.setCodec(SerializationTypeEnum.PROTO_STUFF.getCode());
                rpcMessage.setCompress(CompressTypeEnum.GZIP.getCode());
                rpcMessage.setMessageType(MessageTypeEnum.HEARTBEAT_PING.getCode());
                rpcMessage.setData(MessageTypeEnum.HEARTBEAT_PING.getName());
                ctx.writeAndFlush(rpcMessage).addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
            }
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        //代表通道已连接
        //表示channel活着
        ctx.fireChannelActive();
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        //代表连接关闭了
        log.info("服务端连接关闭:{}",ctx.channel().remoteAddress());
        //这里用了watchdog清理缓存

        //标识channel不活着
        ctx.fireChannelInactive();
    }
}

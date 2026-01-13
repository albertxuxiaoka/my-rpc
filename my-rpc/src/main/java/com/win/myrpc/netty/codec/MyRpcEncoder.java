package com.win.myrpc.netty.codec;


import com.win.myrpc.compress.Compress;
import com.win.myrpc.constants.CompressTypeEnum;
import com.win.myrpc.constants.MyRpcConstants;
import com.win.myrpc.constants.SerializationTypeEnum;
import com.win.myrpc.exception.MyRpcException;
import com.win.myrpc.message.MyMessage;
import com.win.myrpc.netty.serialize.Serializer;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;

import java.util.ServiceLoader;
import java.util.concurrent.atomic.AtomicInteger;


public class MyRpcEncoder extends MessageToByteEncoder<MyMessage> {

    private static final AtomicInteger ATOMIC_INTEGER = new AtomicInteger(0);
    // 4B  magic number（魔法数）
    // 1B version（版本）
    // 4B full length（消息长度）
    // 1B messageType（消息类型）
    // 1B codec（序列化类型）
    // 1B compress（压缩类型）
    // 4B  requestId（请求的Id）
    @Override
    protected void encode(ChannelHandlerContext ctx, MyMessage msg, ByteBuf out) throws Exception {

        out.writeBytes(MyRpcConstants.MAGIC_NUMBER);
        out.writeByte(MyRpcConstants.VERSION);
        // 预留数据长度位置
        out.writerIndex(out.writerIndex() + 4);
        byte messageType = msg.getMessageType();
        out.writeByte(messageType);
        out.writeByte(msg.getCodec());
        out.writeByte(msg.getCompress());
        //请求id 原子操作 线程安全 相对加锁 效率高
//        这个message里面不是有requestId吗？
//        还是说传输的时候里面没有写，而是返回的时候再写的
//        实际结果是无所谓，因为MyMessage根本就没有用到后面的requestId，估计是在构造的时候就是空，就没有写
        int requestId = ATOMIC_INTEGER.getAndIncrement();
        msg.setRequestId(requestId);
        out.writeInt(requestId);
        // build full length
        byte[] bodyBytes = null;
        //header 长度为 16
        int fullLength = MyRpcConstants.HEAD_LENGTH;
        // fullLength = head length + body length
        // 序列化数据
        Serializer serializer = loadSerializer(msg.getCodec());
        bodyBytes = serializer.serialize(msg.getData());
        // 压缩数据
        Compress compress = loadCompress(msg.getCompress());
        bodyBytes = compress.compress(bodyBytes);
        fullLength += bodyBytes.length;
        out.writeBytes(bodyBytes);
        int writeIndex = out.writerIndex();
        //将fullLength写入之前的预留的位置
        out.writerIndex(writeIndex - fullLength + MyRpcConstants.MAGIC_NUMBER.length + 1);
        out.writeInt(fullLength);
        out.writerIndex(writeIndex);

    }

    private Serializer loadSerializer(byte codecType) {
        String serializerName = SerializationTypeEnum.getName(codecType);
        ServiceLoader<Serializer> load = ServiceLoader.load(Serializer.class);
        for (Serializer serializer : load) {
            if (serializer.name().equals(serializerName)) {
                return serializer;
            }
        }
        throw new MyRpcException("无对应的序列化类型");
    }

    private Compress loadCompress(byte compressType) {
        String compressName = CompressTypeEnum.getName(compressType);
//        ServiceLoader自动加载com.win.myrpc.compress.Compress中所标注的所有压缩方法实现了compress的类
//        然后通过遍历获得其中名字与本次压缩方式相同的compress并且返回
        ServiceLoader<Compress> load = ServiceLoader.load(Compress.class);
        for (Compress compress : load) {
            if (compress.name().equals(compressName)) {
                return compress;
            }
        }
        throw new MyRpcException("无对应的压缩类型");
    }
}

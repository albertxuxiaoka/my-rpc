package com.win.myrpc.netty.codec;


import com.win.myrpc.compress.Compress;
import com.win.myrpc.constants.CompressTypeEnum;
import com.win.myrpc.constants.MessageTypeEnum;
import com.win.myrpc.constants.MyRpcConstants;
import com.win.myrpc.constants.SerializationTypeEnum;
import com.win.myrpc.exception.MyRpcException;
import com.win.myrpc.message.MyMessage;
import com.win.myrpc.message.MyRequest;
import com.win.myrpc.message.MyResponse;
import com.win.myrpc.netty.serialize.Serializer;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;

import java.util.ServiceLoader;


/**
 *   0     1     2     3     4        5     6     7     8         9          10      11     12  13  14   15 16
 *   +-----+-----+-----+-----+--------+----+----+----+------+-----------+-------+----- --+-----+-----+-------+
 *   |   magic   code        |version | full length         | messageType| codec|compress|    RequestId       |
 *   +-----------------------+--------+---------------------+-----------+-----------+-----------+------------+
 *   |                                                                                                       |
 *   |                                         body                                                          |
 *   |                                                                                                       |
 *   |                                        ... ...                                                        |
 *   +-------------------------------------------------------------------------------------------------------+
 * 4B  magic code（魔法数）   1B version（版本）   4B full length（消息长度）    1B messageType（消息类型）
 * 1B compress（压缩类型） 1B codec（序列化类型）    4B  requestId（请求的Id）
 * body（object类型数据）
 */
public class MyRpcDecoder extends LengthFieldBasedFrameDecoder {

    /**
     *
     * @param maxFrameLength 最大帧长度。它决定可以接收的数据的最大长度。如果超过，数据将被丢弃,根据实际环境定义
     * @param lengthFieldOffset 数据长度字段开始的偏移量, magic code+version=长度为5
     * @param lengthFieldLength 消息长度的大小  full length（消息长度） 长度为4
     * @param lengthAdjustment 补偿值 lengthAdjustment+数据长度取值=长度字段之后剩下包的字节数(x + 16=7 so x = -9)
     *                         实际上这个LengthFieldBasedFrameDecoder 会默认把full length结束后开始一次性读取FL长度的内容，
     *                         但是实际上这个长度多了，因为前面的5Byte和总长度的4byte总计9Byte已经被读取了，会导致超读
     *                         所以需要减去需要读取的9Byte
     * @param initialBytesToStrip 忽略的字节长度，如果要接收所有的header+body 则为0，如果只接收body 则为header的长度 ,我们这为0
     */
    public MyRpcDecoder(int maxFrameLength, int lengthFieldOffset, int lengthFieldLength, int lengthAdjustment, int initialBytesToStrip) {
        super(maxFrameLength, lengthFieldOffset, lengthFieldLength, lengthAdjustment, initialBytesToStrip);
    }

    public MyRpcDecoder(){
        this(8 * 1024 * 1024,5,4,-9,0);
    }




    @Override
    protected Object decode(ChannelHandlerContext ctx, ByteBuf in) throws Exception {
        Object decoded = super.decode(ctx, in);
        if (decoded instanceof ByteBuf) {
            ByteBuf frame = (ByteBuf) decoded;
            try {
                return decodeFrame(frame);
            } finally {
                frame.release(); // 避免内存泄漏
            }
        }
        return decoded;
    }

    private Object decodeFrame(ByteBuf in) {
        // 1. 校验 Magic Number（高效方式）
        if (!in.isReadable(MyRpcConstants.MAGIC_NUMBER.length)) {
            throw new MyRpcException("数据不足，无法读取 Magic Number");
        }
        if (!in.readSlice(MyRpcConstants.MAGIC_NUMBER.length)
                .equals(in.alloc().buffer(MyRpcConstants.MAGIC_NUMBER.length)
                        .writeBytes(MyRpcConstants.MAGIC_NUMBER))) {
            throw new MyRpcException("未知的 Magic Number");
        }

        // 2. 校验版本
        if (!in.isReadable(1)) {
            throw new MyRpcException("数据不足，无法读取 Version");
        }
        byte version = in.readByte();
        if (version != MyRpcConstants.VERSION) {
            throw new MyRpcException("未知的协议版本: " + version);
        }

        // 3. 读取 Full Length 并校验合理性
        if (!in.isReadable(4)) {
            throw new MyRpcException("数据不足，无法读取 Full Length");
        }
        int fullLength = in.readInt();

        // 校验 fullLength 合理性
        if (fullLength < MyRpcConstants.HEAD_LENGTH) {
            throw new MyRpcException("非法的 Full Length: " + fullLength + "（小于头部长度）");
        }
        if (fullLength > MyRpcConstants.MAX_FRAME_LENGTH) {
            throw new MyRpcException("非法的 Full Length: " + fullLength + "（超过最大帧限制）");
        }

        // 4. 读取其他头部字段
        if (!in.isReadable(7)) { // messageType(1) + codec(1) + compress(1) + requestId(4) = 7 bytes
            throw new MyRpcException("数据不足，无法读取完整头部");
        }
        byte messageType = in.readByte();
        byte codecType = in.readByte();
        byte compressType = in.readByte();
        int requestId = in.readInt();

        // 5. 计算 body 长度
        int bodyLength = fullLength - MyRpcConstants.HEAD_LENGTH;
        Object data = null;

        if (bodyLength > 0) {
            if (!in.isReadable(bodyLength)) {
                throw new MyRpcException("声明的 Body 长度与实际不符");
            }

            byte[] bodyData = new byte[bodyLength];
            in.readBytes(bodyData);

            // 解压缩
            Compress compress = loadCompress(compressType);
            bodyData = compress.decompress(bodyData);

            // 反序列化
            Serializer serializer = loadSerializer(codecType);
            Class<?> clazz = getMessageClass(messageType);
            if (messageType == MessageTypeEnum.HEARTBEAT_PING.getCode()) {
                data = MessageTypeEnum.HEARTBEAT_PING.getName();
            } else if (messageType == MessageTypeEnum.HEARTBEAT_PONG.getCode()) {
                data = MessageTypeEnum.HEARTBEAT_PONG.getName();
            } else {
                data = serializer.deserialize(bodyData, clazz);
            }
        }

        // 6. 构建并返回 MyMessage
        return MyMessage.builder()
                .messageType(messageType)
                .codec(codecType)
                .compress(compressType)
                .requestId(requestId)
                .data(data)
                .build();
    }

    private Class<?> getMessageClass(byte messageType) {
        switch (messageType) {
            case 0x01: // REQUEST
                return MyRequest.class;
            case 0x02: // RESPONSE
                return MyResponse.class;
            default:
                // 心跳等无 body 消息，返回 Object 或 null 均可
                return Object.class;
        }
    }

    private void checkVersion(ByteBuf in) {
        byte b = in.readByte();
        if (b != MyRpcConstants.VERSION){
            throw new MyRpcException("未知的version");
        }
    }

    private void checkMagicNumber(ByteBuf in) {
        byte[] tmp = new byte[MyRpcConstants.MAGIC_NUMBER.length];
        in.readBytes(tmp);
        for (int i = 0;i< tmp.length;i++) {
            if (tmp[i] != MyRpcConstants.MAGIC_NUMBER[i]){
                throw new MyRpcException("未知的magic number");
            }
        }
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


package com.win.myrpc.constants;

public class MyRpcConstants {

    public static final byte[] MAGIC_NUMBER = {(byte)'k',(byte)'o',(byte)'b',(byte)'e'};

    public static final int VERSION = 1;

    public static final int HEAD_LENGTH = 16;
    public static final int MAX_FRAME_LENGTH = 8 * 1024 * 1024;

//    在MessageTypeEnum中已经定义了下面的内容，不要左右脑互搏
//    //ping
//    public static final byte HEARTBEAT_REQUEST_TYPE = 3;
//    //pong
//    public static final byte HEARTBEAT_RESPONSE_TYPE = 4;
//
//    public static final String PING = "ping";
//    public static final String PONG = "pong";

    public static final String RANDOM_LOAD_BALANCE = "random";
    public static final String ROUND_ROBIN_LOAD_BALANCE = "roundRobin";
}
package com.win.myrpc.message;


import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class MyMessage {

    //rpc message type
    private byte messageType;
    //serialization type
    private byte codec;
    //compress type
    private byte compress;
    //request id
    private int requestId;
    //request data
    private Object data;

}

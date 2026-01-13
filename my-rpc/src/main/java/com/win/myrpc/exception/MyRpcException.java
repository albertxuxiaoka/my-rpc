package com.win.myrpc.exception;

public class MyRpcException extends RuntimeException {

    public MyRpcException(){
        super();
    }

    public MyRpcException(String msg){
        super(msg);
    }

    public MyRpcException(String msg, Exception e){
        super(msg,e);
    }
}


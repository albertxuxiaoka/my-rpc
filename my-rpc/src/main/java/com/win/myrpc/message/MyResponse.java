package com.win.myrpc.message;

import lombok.*;

import java.io.Serializable;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class MyResponse<T> implements Serializable {

    private String requestId;
    /**
     * response code
     */
    private Integer code;
    /**
     * response message
     */
    private String message;
    /**
     * response body
     */
    private T data;

    public static <T> MyResponse<T> success(T data, String requestId) {
        MyResponse<T> response = new MyResponse<>();
        response.setCode(200);
        response.setMessage("success");
        response.setRequestId(requestId);
        if (null != data) {
            response.setData(data);
        }
        return response;
    }

    public static <T> MyResponse<T> fail(String message) {
        MyResponse<T> response = new MyResponse<>();
        response.setCode(500);
        response.setMessage(message);
        return response;
    }

}

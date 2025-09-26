package com.wly.rpc.core.exception;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

@Data
@EqualsAndHashCode(callSuper = true)
public class RpcException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 8945107250036902739L;

    public static final String DEFAULT_ERROR_CODE = "-1";

    private String errorCode;

    private String errorMsg;

    public RpcException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.errorMsg = message;
    }

    public RpcException(String message) {
        super(message);
        this.errorCode = DEFAULT_ERROR_CODE;
        this.errorMsg = message;
    }

    public RpcException(String message, Throwable cause) {
        super(cause);
        this.errorCode = DEFAULT_ERROR_CODE;
        this.errorMsg = message;
    }
}

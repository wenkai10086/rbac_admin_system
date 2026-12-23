package com.example.rbac.common;

/**
 * 业务异常：由 Service 层抛出，由全局异常处理器转换为统一返回体。
 */
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(ErrorCode errorCode) {
        this(errorCode.code(), errorCode.message());
    }

    public BusinessException(ErrorCode errorCode, String message) {
        this(errorCode.code(), message);
    }

    public int getCode() {
        return code;
    }
}

package com.wly.rpc.core.client;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wly.rpc.core.exception.RpcException;
import com.wly.rpc.core.protocol.RpcResponse;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

public class RpcResponseHelper {
    private static final ObjectMapper objectMapper = new ObjectMapper();
    public static Object convertResult(Object result, Type returnType) {
        if (result == null) {
            return null;
        }

        // 如果类型已经是目标类型，直接返回
        if (returnType instanceof Class && ((Class<?>) returnType).isInstance(result)) {
            return result;
        }

        try {
            // 使用Jackson进行类型转换
            JavaType javaType = getJavaType(returnType);
            return objectMapper.convertValue(result, javaType);
        } catch (Exception e) {
            throw new RpcException("结果类型转换失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取JavaType
     */
    private static JavaType getJavaType(Type type) {
        if (type instanceof Class) {
            return objectMapper.getTypeFactory().constructType((Class<?>) type);
        } else if (type instanceof ParameterizedType parameterizedType) {
            Class<?> rawType = (Class<?>) parameterizedType.getRawType();
            Type[] actualTypeArguments = parameterizedType.getActualTypeArguments();

            JavaType[] javaTypes = new JavaType[actualTypeArguments.length];
            for (int i = 0; i < actualTypeArguments.length; i++) {
                javaTypes[i] = getJavaType(actualTypeArguments[i]);
            }

            return objectMapper.getTypeFactory().constructParametricType(rawType, javaTypes);
        } else {
            // 其他类型处理
            return objectMapper.getTypeFactory().constructType(type);
        }
    }

    public static RpcResponse createErrorResponse(String requestId, String error) {
        RpcResponse response = new RpcResponse();
        response.setRequestId(requestId);
        response.setSuccess(false);
        response.setError(error);
        return response;
    }
}

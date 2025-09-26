package com.wly.rpc.core.client;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wly.rpc.core.exception.RpcException;
import com.wly.rpc.core.protocol.RpcRequest;
import com.wly.rpc.core.protocol.RpcResponse;
import com.wly.rpc.core.transport.RpcClient;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.UUID;

/**
 * RPC调用处理器
 */
public class RpcInvocationHandler implements InvocationHandler {
    
    private final Class<?> interfaceClass;
    private final String serviceVersion;
    private final long timeout;
    private final RpcClient rpcClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    public RpcInvocationHandler(Class<?> interfaceClass, String serviceVersion, long timeout, RpcClient rpcClient) {
        this.interfaceClass = interfaceClass;
        this.serviceVersion = serviceVersion;
        this.timeout = timeout;
        this.rpcClient = rpcClient;
    }
    
    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        // 过滤Object类的方法
        if (Object.class.equals(method.getDeclaringClass())) {
            return method.invoke(this, args);
        }
        
        // 构建RPC请求
        RpcRequest request = new RpcRequest();
        request.setRequestId(UUID.randomUUID().toString());
        request.setClassName(interfaceClass.getName());
        request.setMethodName(method.getName());
        request.setParameterTypes(method.getParameterTypes());
        request.setParameters(args);
        request.setServiceVersion(serviceVersion);
        
        // 发送请求并获取响应
        RpcResponse response = rpcClient.sendRequest(request, interfaceClass.getName(), timeout);

        if (response.isSuccess()) {
            return convertResult(response.getResult(), method.getGenericReturnType());
        } else {
            throw new RpcException("远程调用失败: " + response.getError());
        }
    }

    /**
     * 转换结果类型
     */
    private Object convertResult(Object result, Type returnType) {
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
    private JavaType getJavaType(Type type) {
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
}
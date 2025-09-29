package com.wly.rpc.core.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wly.rpc.annotation.RpcReference;
import com.wly.rpc.core.exception.RpcException;
import com.wly.rpc.core.protocol.RpcRequest;
import com.wly.rpc.core.protocol.RpcResponse;
import com.wly.rpc.core.transport.RpcClient;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.UUID;

/**
 * RPC调用处理器
 */
public class RpcInvocationHandler implements InvocationHandler {

    private final Class<?> interfaceClass;
    private final RpcReference rpcReference;
    private final RpcClient rpcClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public RpcInvocationHandler(Class<?> interfaceClass, RpcReference rpcReference, RpcClient rpcClient) {
        this.interfaceClass = interfaceClass;
        this.rpcReference = rpcReference;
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
        request.setServiceVersion(rpcReference.serviceVersion());

        // 发送请求并获取响应
        RpcResponse response = rpcClient.sendRequest(request, interfaceClass.getName(), rpcReference,  method.getGenericReturnType());

        if (response == null) {
            return null;
        } else if (response.isSuccess()) {
            return RpcResponseHelper.convertResult(response.getResult(), method.getGenericReturnType());
        } else {
            throw new RpcException("远程调用失败: " + response.getError());
        }
    }
}
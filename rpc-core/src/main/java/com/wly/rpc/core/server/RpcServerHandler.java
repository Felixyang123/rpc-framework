package com.wly.rpc.core.server;

import com.wly.rpc.core.protocol.RpcRequest;
import com.wly.rpc.core.protocol.RpcResponse;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Method;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * RPC服务器请求处理器
 */
@Slf4j
@ChannelHandler.Sharable
public class RpcServerHandler extends SimpleChannelInboundHandler<RpcRequest> {
    
    private final ExecutorService executorService;
    private final ServiceRegistryManager serviceRegistryManager;

    public RpcServerHandler(ServiceRegistryManager serviceRegistryManager) {
        this.serviceRegistryManager = serviceRegistryManager;
        // 使用可配置的线程池
        this.executorService = Executors.newFixedThreadPool(
            Runtime.getRuntime().availableProcessors() * 2
        );
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, RpcRequest request) throws Exception {
        log.debug("接收到RPC请求: {}", request.getRequestId());
        
        // 使用线程池处理请求，避免阻塞Netty的I/O线程
        executorService.submit(() -> {
            RpcResponse response = handleRequest(request);
            ctx.writeAndFlush(response).addListener(future -> {
                if (future.isSuccess()) {
                    log.debug("响应发送成功: {}", request.getRequestId());
                } else {
                    log.error("响应发送失败: {}", request.getRequestId(), future.cause());
                }
            });
        });
    }
    
    /**
     * 处理RPC请求
     */
    private RpcResponse handleRequest(RpcRequest request) {
        RpcResponse response = new RpcResponse();
        response.setRequestId(request.getRequestId());
        
        try {
            // 验证请求
            if (!validateRequest(request)) {
                response.setSuccess(false);
                response.setError("请求参数验证失败");
                return response;
            }
            
            // 获取服务实例
            Object serviceBean = serviceRegistryManager.getService(request.getClassName(), request.getServiceVersion());
            if (serviceBean == null) {
                response.setSuccess(false);
                response.setError("服务未找到: " + request.getClassName());
                return response;
            }
            
            // 执行方法调用
            Object result = invokeMethod(serviceBean, request);
            response.setResult(result);
            response.setSuccess(true);
            
            log.debug("RPC调用成功: {}#{}(), result: {}", 
                     request.getClassName(), request.getMethodName(), result);
                     
        } catch (Exception e) {
            log.error("RPC调用失败: {}#{}(), error: {}", 
                     request.getClassName(), request.getMethodName(), e.getMessage(), e);
            
            response.setSuccess(false);
            response.setError("服务调用异常: " + e.getMessage());
        }
        
        return response;
    }
    
    /**
     * 验证请求参数
     */
    private boolean validateRequest(RpcRequest request) {
        if (request.getClassName() == null || request.getClassName().isEmpty()) {
            log.warn("请求类名为空");
            return false;
        }
        
        if (request.getMethodName() == null || request.getMethodName().isEmpty()) {
            log.warn("请求方法名为空");
            return false;
        }
        
        // 检查参数类型和参数数量是否匹配
        if (request.getParameterTypes() != null && request.getParameters() != null) {
            if (request.getParameterTypes().length != request.getParameters().length) {
                log.warn("参数类型数量与参数值数量不匹配");
                return false;
            }
        }
        
        return true;
    }
    
    /**
     * 反射调用方法
     */
    private Object invokeMethod(Object serviceBean, RpcRequest request) throws Exception {
        // 获取方法参数类型
        Class<?>[] parameterTypes = request.getParameterTypes();
        Object[] parameters = request.getParameters();
        
        // 处理参数类型（如果客户端传递的是基本类型，需要转换为包装类型）
        if (parameterTypes != null) {
            parameterTypes = convertParameterTypes(parameterTypes);
            parameters = convertParameters(parameters, parameterTypes);
        }
        
        // 获取方法
        Method method = findMethod(serviceBean.getClass(), request.getMethodName(), parameterTypes);
        if (method == null) {
            throw new NoSuchMethodException("方法未找到: " + request.getMethodName());
        }
        
        // 设置方法可访问
        method.setAccessible(true);
        
        // 执行方法调用
        return method.invoke(serviceBean, parameters);
    }
    
    /**
     * 查找方法
     */
    private Method findMethod(Class<?> clazz, String methodName, Class<?>[] parameterTypes) {
        try {
            return clazz.getMethod(methodName, parameterTypes);
        } catch (NoSuchMethodException e) {
            // 尝试从所有方法中查找（包括父类方法）
            Method[] methods = clazz.getMethods();
            for (Method method : methods) {
                if (method.getName().equals(methodName) && 
                    isParameterTypesMatch(method.getParameterTypes(), parameterTypes)) {
                    return method;
                }
            }
            return null;
        }
    }
    
    /**
     * 检查参数类型是否匹配
     */
    private boolean isParameterTypesMatch(Class<?>[] methodTypes, Class<?>[] requestTypes) {
        if (methodTypes.length != requestTypes.length) {
            return false;
        }
        
        for (int i = 0; i < methodTypes.length; i++) {
            if (!methodTypes[i].isAssignableFrom(requestTypes[i])) {
                return false;
            }
        }
        
        return true;
    }
    
    /**
     * 转换参数类型（处理基本类型）
     */
    private Class<?>[] convertParameterTypes(Class<?>[] parameterTypes) {
        Class<?>[] convertedTypes = new Class<?>[parameterTypes.length];
        
        for (int i = 0; i < parameterTypes.length; i++) {
            convertedTypes[i] = convertPrimitiveType(parameterTypes[i]);
        }
        
        return convertedTypes;
    }
    
    /**
     * 转换基本类型为包装类型
     */
    private Class<?> convertPrimitiveType(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        
        if (type == int.class) return Integer.class;
        if (type == long.class) return Long.class;
        if (type == double.class) return Double.class;
        if (type == float.class) return Float.class;
        if (type == boolean.class) return Boolean.class;
        if (type == byte.class) return Byte.class;
        if (type == char.class) return Character.class;
        if (type == short.class) return Short.class;
        
        return type;
    }
    
    /**
     * 转换参数值
     */
    private Object[] convertParameters(Object[] parameters, Class<?>[] parameterTypes) {
        if (parameters == null) {
            return null;
        }
        
        Object[] convertedParams = new Object[parameters.length];
        
        for (int i = 0; i < parameters.length; i++) {
            convertedParams[i] = convertParameter(parameters[i], parameterTypes[i]);
        }
        
        return convertedParams;
    }
    
    /**
     * 转换单个参数值
     */
    private Object convertParameter(Object parameter, Class<?> targetType) {
        if (parameter == null) {
            return null;
        }
        
        // 如果类型匹配，直接返回
        if (targetType.isInstance(parameter)) {
            return parameter;
        }
        
        // 处理数字类型的转换
        if (parameter instanceof Number) {
            Number number = (Number) parameter;
            if (targetType == Integer.class || targetType == int.class) {
                return number.intValue();
            } else if (targetType == Long.class || targetType == long.class) {
                return number.longValue();
            } else if (targetType == Double.class || targetType == double.class) {
                return number.doubleValue();
            } else if (targetType == Float.class || targetType == float.class) {
                return number.floatValue();
            }
        }
        
        // 其他类型转换可以在这里扩展
        
        return parameter;
    }
    
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        log.error("RPC服务器处理异常", cause);
        ctx.close();
    }
    
    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        log.debug("客户端连接: {}", ctx.channel().remoteAddress());
        super.channelActive(ctx);
    }
    
    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        log.debug("客户端断开连接: {}", ctx.channel().remoteAddress());
        super.channelInactive(ctx);
    }
    
    @Override
    public void channelReadComplete(ChannelHandlerContext ctx) throws Exception {
        ctx.flush();
    }
    
    /**
     * 关闭线程池
     */
    public void shutdown() {
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }
}
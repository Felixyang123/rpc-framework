package com.wly.rpc.core.client;

import com.wly.rpc.annotation.RpcReference;
import com.wly.rpc.core.exception.RpcException;
import com.wly.rpc.core.transport.RpcClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Proxy;

@Slf4j
public class RpcReferenceProcessor implements BeanPostProcessor {
    @Autowired
    private RpcClient rpcClient;

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        ReflectionUtils.doWithFields(bean.getClass(), field -> {
            RpcReference rpcReference = field.getAnnotation(RpcReference.class);
            if (rpcReference != null) {
                Object proxy = createProxy(field.getType(), rpcReference);
                field.setAccessible(true);
                try {
                    field.set(bean, proxy);
                } catch (IllegalAccessException e) {
                    throw new RpcException("注入RPC代理失败", e);
                }
            }
        });
        return bean;
    }

    private Object createProxy(Class<?> interfaceClass, RpcReference rpcReference) {
        return Proxy.newProxyInstance(
                interfaceClass.getClassLoader(),
                new Class<?>[]{interfaceClass},
                new RpcInvocationHandler(interfaceClass, rpcReference.serviceVersion(), rpcReference.timeout(), rpcClient)
        );
    }
}
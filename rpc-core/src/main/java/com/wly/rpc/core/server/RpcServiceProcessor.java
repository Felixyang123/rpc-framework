package com.wly.rpc.core.server;

import com.wly.rpc.annotation.RpcService;
import com.wly.rpc.core.protocol.ServiceInfo;
import com.wly.rpc.core.registry.ServiceRegistry;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanPostProcessor;

public class RpcServiceProcessor implements BeanPostProcessor {
    @Autowired
    private ServiceRegistry serviceRegistry;
    
    @Value("${rpc.server.port:8080}")
    private int port;
    
    @Value("${rpc.server.host:localhost}")
    private String host;

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        RpcService rpcService = bean.getClass().getAnnotation(RpcService.class);
        if (rpcService != null) {
            ServiceInfo serviceInfo = new ServiceInfo();
            serviceInfo.setServiceName(rpcService.serviceInterface().getName());
            serviceInfo.setVersion(rpcService.serviceVersion());
            serviceInfo.setHost(host);
            serviceInfo.setPort(port);
            serviceRegistry.register(serviceInfo);
        }
        return bean;
    }
}
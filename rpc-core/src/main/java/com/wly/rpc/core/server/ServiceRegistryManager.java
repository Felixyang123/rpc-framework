package com.wly.rpc.core.server;

import com.wly.rpc.annotation.RpcService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 服务注册管理器
 */
@Slf4j
public class ServiceRegistryManager implements ApplicationContextAware {
    
    private ApplicationContext applicationContext;
    private final Map<String, Object> serviceMap = new ConcurrentHashMap<>();
    
    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }
    
    @PostConstruct
    public void init() {
        // 扫描所有带有@RpcService注解的Bean
        Map<String, Object> serviceBeans = applicationContext.getBeansWithAnnotation(RpcService.class);
        
        for (Object serviceBean : serviceBeans.values()) {
            RpcService rpcService = serviceBean.getClass().getAnnotation(RpcService.class);
            if (rpcService != null) {
                String serviceKey = buildServiceKey(
                    rpcService.serviceInterface().getName(),
                    rpcService.serviceVersion()
                );
                serviceMap.put(serviceKey, serviceBean);
                log.debug("Register service: {}", serviceKey);
            }
        }
    }
    
    private String buildServiceKey(String className, String version) {
        if (version == null || version.isEmpty()) {
            return className;
        }
        return className + ":" + version;
    }

    public Object getService(String className, String version) {
        return serviceMap.get(buildServiceKey(className, version));
    }
}
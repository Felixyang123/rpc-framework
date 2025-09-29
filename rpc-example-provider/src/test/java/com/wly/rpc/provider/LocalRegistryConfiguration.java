package com.wly.rpc.provider;

import com.wly.rpc.core.registry.LocalServiceRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LocalRegistryConfiguration {

    @Bean
    public LocalServiceRegistry localServiceRegistry() {
        return new LocalServiceRegistry();
    }

    @Bean
    public RequestCallTypeTest.TestCallable testCallable() {
        return new RequestCallTypeTest.TestCallable();
    }
}

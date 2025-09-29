package com.wly.rpc.provider.local;

import com.wly.rpc.core.registry.LocalServiceRegistry;
import org.springframework.context.annotation.Bean;

//@Configuration
public class LocalRegistryConfiguration {

    @Bean
    public LocalServiceRegistry localServiceRegistry() {
        return new LocalServiceRegistry();
    }
}

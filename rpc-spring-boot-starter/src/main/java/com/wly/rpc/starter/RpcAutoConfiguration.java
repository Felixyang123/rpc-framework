package com.wly.rpc.starter;

import com.wly.config.core.client.RegistryHelper;
import com.wly.config.core.config.RegistryClientProps;
import com.wly.rpc.core.client.RpcReferenceProcessor;
import com.wly.rpc.core.discover.ServiceDiscovery;
import com.wly.rpc.core.loadbalance.LoadBalancer;
import com.wly.rpc.core.loadbalance.RoundRobinLoadBalancer;
import com.wly.rpc.core.registry.RemoteRegistryDiscovery;
import com.wly.rpc.core.registry.ServiceRegistry;
import com.wly.rpc.core.server.RpcServerHandler;
import com.wly.rpc.core.server.RpcServiceProcessor;
import com.wly.rpc.core.server.ServiceRegistryManager;
import com.wly.rpc.core.transport.RpcClient;
import com.wly.rpc.core.transport.RpcServer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@EnableConfigurationProperties(RpcProperties.class)
public class RpcAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ServiceRegistry serviceRegistry(RegistryHelper registryHelper, RegistryClientProps props) {
        return new RemoteRegistryDiscovery(registryHelper, props);
    }

    @Bean
    @ConditionalOnMissingBean
    public LoadBalancer loadBalancer() {
        return new RoundRobinLoadBalancer();
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "rpc.server", name = "enabled", havingValue = "true")
    public RpcServer rpcServer(RpcProperties properties, RpcServerHandler serverHandler) {
        return new RpcServer(properties.getServer().getPort(), serverHandler);
    }

    @Bean
    @ConditionalOnMissingBean
    public ServiceRegistryManager serviceRegistryManager() {
        return new ServiceRegistryManager();
    }

    @Bean
    @ConditionalOnMissingBean
    public RpcServerHandler rpcServerHandler(ServiceRegistryManager serviceRegistryManager) {
        return new RpcServerHandler(serviceRegistryManager);
    }

    @Bean
    @ConditionalOnMissingBean
    public RpcClient rpcClient(ServiceDiscovery serviceDiscovery, LoadBalancer loadBalancer) {
        return new RpcClient(serviceDiscovery, loadBalancer);
    }

    @Bean
    @ConditionalOnMissingBean
    public RpcServiceProcessor rpcServiceProcessor() {
        return new RpcServiceProcessor();
    }

    @Bean
    @ConditionalOnMissingBean
    public RpcReferenceProcessor rpcReferenceProcessor() {
        return new RpcReferenceProcessor();
    }
}
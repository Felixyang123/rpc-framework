package com.wly.rpc.core.loadbalance;

import com.wly.rpc.core.exception.RpcException;
import com.wly.rpc.core.protocol.ServiceInfo;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class RoundRobinLoadBalancer implements LoadBalancer {
    private final AtomicInteger counter = new AtomicInteger(0);

    @Override
    public ServiceInfo select(List<ServiceInfo> services) {
        if (CollectionUtils.isEmpty(services  )) {
            throw new RpcException("没有可用的服务实例");
        }
        int index = counter.getAndIncrement() % services.size();
        if (index < 0) {
            counter.set(0);
            index = 0;
        }
        return services.get(index);
    }
}
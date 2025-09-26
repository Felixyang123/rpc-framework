package com.wly.rpc.core.loadbalance;

import com.wly.rpc.core.protocol.ServiceInfo;

import java.util.List;

public interface LoadBalancer {
    ServiceInfo select(List<ServiceInfo> services);
}
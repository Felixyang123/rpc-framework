package com.wly.rpc.core.registry;

import com.wly.rpc.core.discover.ServiceDiscovery;
import com.wly.rpc.core.exception.RpcException;
import com.wly.rpc.core.protocol.ServiceInfo;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class LocalServiceRegistry implements ServiceRegistry, ServiceDiscovery {
    private final ConcurrentMap<String, CopyOnWriteArrayList<ServiceInfo>> serviceMap = new ConcurrentHashMap<>();

    @Override
    public void register(ServiceInfo serviceInfo) {
        try {
            CopyOnWriteArrayList<ServiceInfo> serviceInfos = serviceMap.computeIfAbsent(serviceInfo.getServiceName(), k -> new CopyOnWriteArrayList<>());
            serviceInfos.add(serviceInfo);
        } catch (RpcException e) {
            throw new RpcException("服务注册失败", e);
        }
    }

    @Override
    public void deregister(ServiceInfo serviceInfo) {
        try {
            CopyOnWriteArrayList<ServiceInfo> serviceInfos = serviceMap.computeIfAbsent(serviceInfo.getServiceName(), k -> new CopyOnWriteArrayList<>());
            serviceInfos.remove(serviceInfo);
        } catch (RpcException e) {
            throw new RpcException("服务注销失败", e);
        }
    }

    @Override
    public List<ServiceInfo> discover(String serviceName) {
        return serviceMap.computeIfAbsent(serviceName, k -> new CopyOnWriteArrayList<>());
    }
}
package com.wly.rpc.core.registry;

import com.wly.rpc.core.protocol.ServiceInfo;

public interface ServiceRegistry {
    void register(ServiceInfo serviceInfo);

    void deregister(ServiceInfo serviceInfo);
}

package com.wly.rpc.core.discover;

import com.wly.rpc.core.protocol.ServiceInfo;

import java.util.List;

public interface ServiceDiscovery {
    List<ServiceInfo> discover(String serviceName);
}

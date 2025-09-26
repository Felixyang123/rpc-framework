package com.wly.rpc.core.protocol;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServiceInfo {

    private String serviceName;

    private String version;

    private String host;

    private int port;

    private long lastUpdateTime;
}
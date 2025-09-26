package com.wly.rpc.core.registry;

import com.wly.config.core.bean.pojo.InstanceDTO;
import com.wly.config.core.client.RegistryHelper;
import com.wly.config.core.config.RegistryClientProps;
import com.wly.rpc.core.discover.ServiceDiscovery;
import com.wly.rpc.core.protocol.ServiceInfo;
import org.springframework.beans.BeanUtils;

import java.util.List;

public record RemoteRegistryDiscovery(RegistryHelper registryHelper,
                                      RegistryClientProps props) implements ServiceRegistry, ServiceDiscovery {
    @Override
    public void register(ServiceInfo serviceInfo) {
        RegistryClientProps clientProps = new RegistryClientProps();
        BeanUtils.copyProperties(props, clientProps);
        clientProps.setAppname(serviceInfo.getServiceName());
        registryHelper.register(clientProps);
    }

    @Override
    public void deregister(ServiceInfo serviceInfo) {

    }

    @Override
    public List<ServiceInfo> discover(String serviceName) {
        List<InstanceDTO> instanceDTOS = registryHelper.get(serviceName);
        return instanceDTOS.stream().map(instanceDTO -> ServiceInfo.builder().host(instanceDTO.getIp())
                .port(Integer.parseInt(instanceDTO.getPort())).serviceName(serviceName).build()).toList();
    }
}

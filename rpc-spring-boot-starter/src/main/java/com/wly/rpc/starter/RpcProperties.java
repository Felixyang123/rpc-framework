package com.wly.rpc.starter;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rpc")
@Data
public class RpcProperties {
    private String registryServerAddr = "localhost:8848";
    private String env = "dev";
    private Server server = new Server();
    private Client client = new Client();

    @Data
    public static class Server {
        private boolean enabled = true;
        private int port = 8090;
        private String host = "localhost";
    }

    @Data
    public static class Client {
        private long timeout = 5000;
    }
}
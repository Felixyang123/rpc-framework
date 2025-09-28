package com.wly.rpc.core.transport;

import com.wly.rpc.core.client.RpcClientHandler;
import com.wly.rpc.core.client.RpcFuture;
import com.wly.rpc.core.client.RpcRequestHandler;
import com.wly.rpc.core.codec.JsonDecoder;
import com.wly.rpc.core.codec.JsonEncoder;
import com.wly.rpc.core.discover.ServiceDiscovery;
import com.wly.rpc.core.exception.RpcException;
import com.wly.rpc.core.loadbalance.LoadBalancer;
import com.wly.rpc.core.protocol.RpcRequest;
import com.wly.rpc.core.protocol.RpcResponse;
import com.wly.rpc.core.protocol.ServiceInfo;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import io.netty.handler.codec.LengthFieldPrepender;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class RpcClient {
    private final LoadBalancer loadBalancer;
    private final ServiceDiscovery serviceDiscovery;
    private final EventLoopGroup eventLoopGroup;
    private final Map<String, Channel> channelMap = new ConcurrentHashMap<>();

    public RpcClient(ServiceDiscovery serviceDiscovery, LoadBalancer loadBalancer) {
        this.serviceDiscovery = serviceDiscovery;
        this.loadBalancer = loadBalancer;
        this.eventLoopGroup = new NioEventLoopGroup();
    }

    public RpcResponse sendRequest(RpcRequest request, String serviceName, long timeout) {
        try {
            ServiceInfo serviceInfo = loadBalancer.select(serviceDiscovery.discover(serviceName));
            Channel channel = getChannel(serviceInfo);
            
            RpcFuture<RpcResponse> future = new RpcFuture<>(30*1000, channel);
            RpcRequestHandler.put(request.getRequestId(), future);

            // 发送请求
            channel.writeAndFlush(request).addListener((ChannelFutureListener) f -> {
                if (!f.isSuccess()) {
                    // 发送失败，立即完成Future
                    RpcRequestHandler.complete(request.getRequestId(),
                            createErrorResponse(request.getRequestId(), "发送请求失败: " + f.cause().getMessage()));
                }
            });
            
            return future.get(timeout, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            throw new RpcException("RPC调用失败", e);
        }
    }

    private RpcResponse createErrorResponse(String requestId, String error) {
        RpcResponse response = new RpcResponse();
        response.setRequestId(requestId);
        response.setSuccess(false);
        response.setError(error);
        return response;
    }

    private Channel getChannel(ServiceInfo serviceInfo) {
        String key = serviceInfo.getHost() + ":" + serviceInfo.getPort();
        return channelMap.computeIfAbsent(key, k -> {
            Bootstrap bootstrap = new Bootstrap();
            bootstrap.group(eventLoopGroup)
                    .channel(NioSocketChannel.class)
                    .handler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ChannelPipeline pipeline = ch.pipeline();
                            pipeline.addLast(new LengthFieldBasedFrameDecoder(65536, 0, 4, 0, 4));
                            pipeline.addLast(new LengthFieldPrepender(4));
                            pipeline.addLast(new JsonDecoder(RpcResponse.class));
                            pipeline.addLast(new JsonEncoder(RpcRequest.class));
                            pipeline.addLast(new RpcClientHandler());
                        }
                    })
                    .option(ChannelOption.TCP_NODELAY, true)
                    .option(ChannelOption.SO_KEEPALIVE, true);
            
            try {
                return bootstrap.connect(serviceInfo.getHost(), serviceInfo.getPort()).sync().channel();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RpcException("连接服务失败: " + key, e);
            }
        });
    }
}
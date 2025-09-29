package com.wly.rpc.core.transport;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wly.rpc.annotation.RpcReference;
import com.wly.rpc.callable.CallableFactory;
import com.wly.rpc.core.client.*;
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

import java.lang.reflect.Type;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class RpcClient {
    private final LoadBalancer loadBalancer;
    private final ServiceDiscovery serviceDiscovery;
    private final EventLoopGroup eventLoopGroup;
    private final Map<String, Channel> channelMap = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public RpcClient(ServiceDiscovery serviceDiscovery, LoadBalancer loadBalancer) {
        this.serviceDiscovery = serviceDiscovery;
        this.loadBalancer = loadBalancer;
        this.eventLoopGroup = new NioEventLoopGroup();
    }

    public RpcResponse sendRequest(RpcRequest request, String serviceName, RpcReference rpcReference, Type returnType) {
        try {
            ServiceInfo serviceInfo = loadBalancer.select(serviceDiscovery.discover(serviceName));
            Channel channel = getChannel(serviceInfo);

            RpcFuture<RpcResponse> future = new RpcFuture<>(30 * 1000, channel);
            switch (rpcReference.callType()) {
                case SYNC:
                    send(request, future, channel);
                    return future.get(rpcReference.timeout(), TimeUnit.MILLISECONDS);
                case ASYNC:
                    RpcFutureWrapper.setCurrentFuture(new RpcFutureWrapper(future, returnType, objectMapper));
                    send(request, future, channel);
                    return null;
                case ONEWAY:
                    send(request, null, channel);
                    return null;
                case CALLBACK:
                    if (rpcReference.callable() == null) {
                        throw new RpcException("回调函数不能为空: " + serviceName);
                    }
                    Optional.ofNullable(CallableFactory.get(rpcReference.callable())).ifPresent(future::addCallable);
                    send(request, future, channel);
                    return null;
                default:
                    throw new RpcException("不支持的调用方式，当前支持【SYNC、ASYNC、ONEWAY、CALLBACK】");
            }

        } catch (Exception e) {
            throw new RpcException("RPC调用失败", e);
        }
    }

    private void send(RpcRequest request, RpcFuture<RpcResponse> future, Channel channel) {
        Optional.ofNullable(future).ifPresent(f -> RpcRequestHandler.put(request.getRequestId(), f));

        // 发送请求
        channel.writeAndFlush(request).addListener((ChannelFutureListener) f -> {
            if (!f.isSuccess()) {
                // 发送失败，立即完成Future
                RpcRequestHandler.complete(request.getRequestId(),
                        RpcResponseHelper.createErrorResponse(request.getRequestId(), "发送请求失败: " + f.cause().getMessage()));
            }
        });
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
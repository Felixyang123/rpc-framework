package com.wly.rpc.core.client;

import com.wly.rpc.core.protocol.RpcResponse;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import lombok.extern.slf4j.Slf4j;

/**
 * RPC客户端处理器，处理服务器返回的响应
 */
@Slf4j
public class RpcClientHandler extends SimpleChannelInboundHandler<RpcResponse> {

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, RpcResponse response) throws Exception {
        // 收到响应，完成对应的Future
        log.debug("收到RPC响应: {}", response);
        RpcRequestHandler.complete(response.getRequestId(), response);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        log.error("RPC客户端处理异常", cause);
        ctx.close();
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        log.debug("RPC客户端连接断开");
        // 连接断开时，将所有未完成的请求标记为失败
        RpcRequestHandler.cleanupAllRequests(ctx.channel());
        super.channelInactive(ctx);
    }
}
package com.wly.rpc.core.client;

import com.wly.rpc.core.exception.RpcException;
import io.netty.channel.Channel;
import lombok.Getter;
import lombok.Setter;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * RPC异步结果Future
 */
public class RpcFuture<T> extends CompletableFuture<T> {

    private final long createTime;
    @Setter
    private long timeout;

    @Setter
    @Getter
    private Channel channel;

    public RpcFuture() {
        this.createTime = System.currentTimeMillis();
        this.timeout = 30 * 1000; // 默认30秒超时
    }

    public RpcFuture(long timeout, Channel channel) {
        this.createTime = System.currentTimeMillis();
        this.timeout = timeout;
        this.channel = channel;
    }

    /**
     * 获取结果，支持超时
     */
    @Override
    @SuppressWarnings("unchecked")
    public T get() {
        try {
            return super.get(timeout, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            throw new RpcException("RPC调用超时", e);
        } catch (Exception e) {
            throw new RpcException("RPC调用异常", e);
        }
    }

    /**
     * 获取结果，指定超时时间
     */
    public T get(long timeout, TimeUnit unit) {
        try {
            return super.get(timeout, unit);
        } catch (TimeoutException e) {
            throw new RpcException("RPC调用超时", e);
        } catch (Exception e) {
            throw new RpcException("RPC调用异常", e);
        }
    }

    /**
     * 检查是否已超时
     */
    public boolean isTimeout() {
        return System.currentTimeMillis() - createTime > timeout;
    }
}
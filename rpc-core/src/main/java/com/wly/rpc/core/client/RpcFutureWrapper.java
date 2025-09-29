package com.wly.rpc.core.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wly.rpc.core.protocol.RpcResponse;

import java.lang.reflect.Type;
import java.util.Optional;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public record RpcFutureWrapper(RpcFuture<RpcResponse> rpcFuture, Type resultType,
                               ObjectMapper objectMapper) implements Future<Object> {
    private static final ThreadLocal<RpcFutureWrapper> currentFuture = new ThreadLocal<>();

    public static void setCurrentFuture(RpcFutureWrapper future) {
        currentFuture.set(future);
    }

    public static RpcFutureWrapper getCurrentFuture() {
        RpcFutureWrapper futureWrapper = currentFuture.get();
        currentFuture.remove();
        return futureWrapper;
    }

    @Override
    public boolean cancel(boolean mayInterruptIfRunning) {
        return rpcFuture.cancel(mayInterruptIfRunning);
    }

    @Override
    public boolean isCancelled() {
        return rpcFuture.isCancelled();
    }

    @Override
    public boolean isDone() {
        return rpcFuture.isDone();
    }

    @Override
    public Object get() {
        return Optional.ofNullable(rpcFuture.get().getResult()).map(r -> RpcResponseHelper.convertResult(r, resultType)).orElse(null);
    }

    @Override
    public Object get(long timeout, TimeUnit unit) {
        return Optional.ofNullable(rpcFuture.get(timeout, unit).getResult()).map(r -> RpcResponseHelper.convertResult(r, resultType)).orElse(null);
    }
}

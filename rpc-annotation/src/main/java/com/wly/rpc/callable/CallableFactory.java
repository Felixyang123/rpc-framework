package com.wly.rpc.callable;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class CallableFactory {
    private static final ConcurrentMap<Class<? extends RpcCallable>, RpcCallable> callableMap = new ConcurrentHashMap<>();

    public static <T extends RpcCallable> T get(Class<T> clazz) {
        return (T) callableMap.get(clazz);
    }

    public static <T extends RpcCallable> void register(Class<T> clazz, T callable) {
        callableMap.putIfAbsent(clazz, callable);
    }
}

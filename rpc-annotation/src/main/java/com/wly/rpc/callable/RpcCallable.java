package com.wly.rpc.callable;

public interface RpcCallable {

    void onSuccess(Object result);

    void onFailure(Throwable throwable);

    void register();
}

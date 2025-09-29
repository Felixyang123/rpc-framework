package com.wly.rpc.callable;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public abstract class BaseCallable implements RpcCallable {
    @Override
    public void onSuccess(Object result) {
        log.info("RPC exec success callback: {}", result);
        success(result);
        log.info("RPC exec complete callback: {}", result);
    }

    @Override
    public void onFailure(Throwable throwable) {
        log.error("RPC exec failure", throwable);
        failure(throwable);
    }

    protected abstract void success(Object result);

    protected abstract void failure(Throwable throwable);
}

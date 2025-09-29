package com.wly.rpc.callable;

public class NoopCallable extends BaseCallable {

    public NoopCallable() {
        register();
    }

    @Override
    protected void success(Object result) {

    }

    @Override
    protected void failure(Throwable throwable) {

    }

    @Override
    public void register() {
        CallableFactory.register(NoopCallable.class, this);
    }
}

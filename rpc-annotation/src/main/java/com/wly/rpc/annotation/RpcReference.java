package com.wly.rpc.annotation;

import com.wly.rpc.callable.NoopCallable;

import java.lang.annotation.*;

@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RpcReference {
    String serviceVersion() default "1.0.0";

    long timeout() default 5000;

    CallType callType() default CallType.SYNC;

    Class callable() default NoopCallable.class;

    enum CallType {
        SYNC,
        ASYNC,
        ONEWAY,
        CALLBACK
    }
}
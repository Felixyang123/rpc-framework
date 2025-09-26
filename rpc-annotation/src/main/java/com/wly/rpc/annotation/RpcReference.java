package com.wly.rpc.annotation;

import java.lang.annotation.*;

@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RpcReference {
    String serviceVersion() default "1.0.0";

    long timeout() default 5000;
}
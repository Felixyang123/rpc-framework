package com.wly.rpc.annotation;

import java.lang.annotation.*;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RpcService {
    Class<?> serviceInterface();

    String serviceVersion() default "1.0.0";
}

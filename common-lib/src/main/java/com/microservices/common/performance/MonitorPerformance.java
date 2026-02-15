package com.microservices.common.performance;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface MonitorPerformance {
    /**
     * Custom metric name. If empty, uses the method signature.
     */
    String value() default "";

    /**
     * Threshold in milliseconds. Log warning if execution exceeds this.
     */
    long threshold() default 1000;
}

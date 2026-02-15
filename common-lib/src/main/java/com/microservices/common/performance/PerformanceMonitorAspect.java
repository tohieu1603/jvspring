package com.microservices.common.performance;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class PerformanceMonitorAspect {

    private final MeterRegistry meterRegistry;

    @Around("@annotation(monitorPerformance)")
    public Object monitorPerformance(ProceedingJoinPoint joinPoint, MonitorPerformance monitorPerformance) throws Throwable {
        String metricName = monitorPerformance.value().isEmpty()
            ? joinPoint.getSignature().toShortString()
            : monitorPerformance.value();

        Timer.Sample sample = Timer.start(meterRegistry);

        long startTime = System.nanoTime();
        boolean success = true;
        Throwable exception = null;

        try {
            Object result = joinPoint.proceed();
            return result;
        } catch (Throwable t) {
            success = false;
            exception = t;
            throw t;
        } finally {
            long executionTime = System.nanoTime() - startTime;
            long executionTimeMs = TimeUnit.NANOSECONDS.toMillis(executionTime);

            // Record timer metric
            sample.stop(Timer.builder(metricName)
                    .tag("class", joinPoint.getSignature().getDeclaringTypeName())
                    .tag("method", joinPoint.getSignature().getName())
                    .tag("status", success ? "success" : "failure")
                    .description("Method execution time")
                    .register(meterRegistry));

            // Log performance
            if (executionTimeMs > monitorPerformance.threshold()) {
                log.warn("SLOW EXECUTION: Method {}() took {}ms (threshold: {}ms)",
                        joinPoint.getSignature().toShortString(),
                        executionTimeMs,
                        monitorPerformance.threshold());
            } else {
                log.debug("Method {}() executed in {}ms",
                        joinPoint.getSignature().toShortString(),
                        executionTimeMs);
            }

            // Record counter for failures
            if (!success) {
                meterRegistry.counter(metricName + ".failures",
                        "class", joinPoint.getSignature().getDeclaringTypeName(),
                        "method", joinPoint.getSignature().getName(),
                        "exception", exception != null ? exception.getClass().getSimpleName() : "unknown")
                        .increment();
            }
        }
    }
}

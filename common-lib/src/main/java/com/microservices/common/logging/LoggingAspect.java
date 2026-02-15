package com.microservices.common.logging;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.UUID;

@Slf4j
@Aspect
@Component
public class LoggingAspect {

    private static final String CORRELATION_ID = "correlationId";

    @Pointcut("within(@org.springframework.web.bind.annotation.RestController *)")
    public void restController() {}

    @Pointcut("within(@org.springframework.stereotype.Service *)")
    public void service() {}

    @Pointcut("within(@org.springframework.stereotype.Repository *)")
    public void repository() {}

    @Before("restController() || service() || repository()")
    public void logBefore(JoinPoint joinPoint) {
        ensureCorrelationId();

        String className = joinPoint.getSignature().getDeclaringTypeName();
        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();

        log.debug("Entering method: {}.{}() with arguments: {}",
                className, methodName, Arrays.toString(args));
    }

    @AfterReturning(pointcut = "restController() || service() || repository()", returning = "result")
    public void logAfterReturning(JoinPoint joinPoint, Object result) {
        String className = joinPoint.getSignature().getDeclaringTypeName();
        String methodName = joinPoint.getSignature().getName();

        log.debug("Exiting method: {}.{}() with result: {}",
                className, methodName, result);
    }

    @AfterThrowing(pointcut = "restController() || service() || repository()", throwing = "exception")
    public void logAfterThrowing(JoinPoint joinPoint, Throwable exception) {
        String className = joinPoint.getSignature().getDeclaringTypeName();
        String methodName = joinPoint.getSignature().getName();

        log.error("Exception in method: {}.{}() with message: {}",
                className, methodName, exception.getMessage(), exception);
    }

    @Around("@annotation(com.microservices.common.logging.Loggable)")
    public Object logExecutionTime(ProceedingJoinPoint joinPoint) throws Throwable {
        ensureCorrelationId();

        String className = joinPoint.getSignature().getDeclaringTypeName();
        String methodName = joinPoint.getSignature().getName();

        long startTime = System.currentTimeMillis();

        log.info("Starting execution of: {}.{}()", className, methodName);

        Object result;
        try {
            result = joinPoint.proceed();
        } catch (Throwable throwable) {
            long executionTime = System.currentTimeMillis() - startTime;
            log.error("Exception in: {}.{}() - Execution time: {}ms",
                    className, methodName, executionTime, throwable);
            throw throwable;
        }

        long executionTime = System.currentTimeMillis() - startTime;
        log.info("Completed execution of: {}.{}() - Execution time: {}ms",
                className, methodName, executionTime);

        return result;
    }

    private void ensureCorrelationId() {
        if (MDC.get(CORRELATION_ID) == null) {
            MDC.put(CORRELATION_ID, UUID.randomUUID().toString());
        }
    }
}

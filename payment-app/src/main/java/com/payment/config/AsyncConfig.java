package com.payment.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * MULTITHREADING CONFIGURATION
 * ─────────────────────────────
 * Configures a named thread pool for async payment processing.
 * This ensures payments are handled concurrently without blocking the
 * HTTP request thread, making the API responsive under high load.
 *
 * Configuration values are externalized in application.properties.
 */
@Configuration
public class AsyncConfig {

    @Value("${payment.thread.pool.core-size:10}")
    private int corePoolSize;

    @Value("${payment.thread.pool.max-size:50}")
    private int maxPoolSize;

    @Value("${payment.thread.pool.queue-capacity:100}")
    private int queueCapacity;

    @Value("${payment.thread.pool.thread-name-prefix:PaymentExecutor-}")
    private String threadNamePrefix;

    /**
     * Primary executor for all @Async payment operations.
     * Named "paymentTaskExecutor" so Spring knows which pool to use
     * when @Async("paymentTaskExecutor") is declared.
     */
    @Bean(name = "paymentTaskExecutor")
    public Executor paymentTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);      // Always-alive threads
        executor.setMaxPoolSize(maxPoolSize);         // Burst capacity
        executor.setQueueCapacity(queueCapacity);     // Backlog buffer
        executor.setThreadNamePrefix(threadNamePrefix);
        executor.setWaitForTasksToCompleteOnShutdown(true); // Graceful shutdown
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}

package com.tekclover.wms.api.inbound.transaction.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
@EnableAsync
public class AsyncConfiguration {
    @Bean(name = "asyncExecutor")
    public Executor asyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
//        executor.setCorePoolSize(10);
//        executor.setMaxPoolSize(15);
//        executor.setQueueCapacity(110);
//        executor.setCorePoolSize(12);
//        executor.setMaxPoolSize(17);
//        executor.setQueueCapacity(150);
//        executor.setTaskDecorator(new TenantAwareTaskDecorator());
        executor.setCorePoolSize(14);
        executor.setMaxPoolSize(14);                     // keep as in prod: shared across all warehouses
        executor.setQueueCapacity(2000);                 // a go-live burst can wait instead of being rejected
        executor.setTaskDecorator(new TenantAwareTaskDecorator());
        executor.setRejectedExecutionHandler(new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy()); // never reject
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.setThreadNamePrefix("AsyncExecutor-");
        executor.initialize();
        return executor;
    }

    @Bean(name = "asyncExecutorPutAway")
    public Executor asyncExecutorForGrLine() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(14);
        executor.setMaxPoolSize(14);
        executor.setQueueCapacity(100);
        executor.setTaskDecorator(new TenantAwareTaskDecorator());
        executor.setThreadNamePrefix("AsyncExecutorPutAway-");
        executor.initialize();
        return executor;
    }

    @Bean(name = "asyncExecutorInSap")
    public Executor asyncExecutorForSapPushingStatus() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(8);
        executor.setMaxPoolSize(12);
        executor.setQueueCapacity(100);
        executor.setTaskDecorator(new TenantAwareTaskDecorator());
        executor.setThreadNamePrefix("AsyncExecutorInSap-");
        executor.initialize();
        return executor;
    }
}
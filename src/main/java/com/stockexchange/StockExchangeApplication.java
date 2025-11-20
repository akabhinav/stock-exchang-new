package com.stockexchange;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Stock Exchange Application
 * High-performance trading system with event sourcing
 */
@Slf4j
@SpringBootApplication
@EnableAsync
public class StockExchangeApplication {

    public static void main(String[] args) {
        log.info("Starting Stock Exchange System...");
        SpringApplication.run(StockExchangeApplication.class, args);
        log.info("Stock Exchange System started successfully");
    }

    /**
     * Configure thread pool for async processing
     */
    @Bean(name = "taskExecutor")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("exchange-");
        executor.initialize();
        return executor;
    }
}

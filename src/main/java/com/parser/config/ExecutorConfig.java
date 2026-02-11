package com.parser.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.*;

@Configuration
public class ExecutorConfig {

    @Value("${parser.thread-pool.core-size:5}")
    private int corePoolSize;

    @Value("${parser.thread-pool.max-size:10}")
    private int maxPoolSize;

    @Value("${parser.thread-pool.queue-capacity:100}")
    private int queueCapacity;

    @Bean(name = "parserExecutorService")
    public ExecutorService parserExecutorService() {
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                corePoolSize,
                maxPoolSize,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(queueCapacity),
                new ThreadFactory() {
                    private int counter = 0;
                    @Override
                    public Thread newThread(Runnable r) {
                        Thread thread = new Thread(r, "parser-thread-" + counter++);
                        thread.setDaemon(false);
                        return thread;
                    }
                },
                new ThreadPoolExecutor.CallerRunsPolicy()
        );

        executor.allowCoreThreadTimeOut(false);
        return executor;
    }
}

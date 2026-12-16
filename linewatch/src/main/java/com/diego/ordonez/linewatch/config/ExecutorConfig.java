package com.diego.ordonez.linewatch.config;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ExecutorConfig {

    @Bean(name = "executorEstaciones", destroyMethod = "")
    public ExecutorService executorEstaciones() {

        return Executors.newCachedThreadPool();
    }
}
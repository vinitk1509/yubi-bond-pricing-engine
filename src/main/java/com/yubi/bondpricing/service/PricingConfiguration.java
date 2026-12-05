package com.yubi.bondpricing.service;

import com.yubi.bondpricing.elasticity.DemandElasticityAnalyzer;
import com.yubi.bondpricing.engine.BondPricingEngine;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Configuration
public class PricingConfiguration {

    private ExecutorService batchExecutor;

    @Bean
    public BondPricingEngine bondPricingEngine() {
        return BondPricingEngine.createDefault();
    }

    @Bean
    public DemandElasticityAnalyzer demandElasticityAnalyzer() {
        return new DemandElasticityAnalyzer();
    }

    @Bean(name = "batchPricingExecutor")
    public ExecutorService batchPricingExecutor(
            @Value("${yubi.pricing.batch.pool-size:4}") int poolSize,
            @Value("${yubi.pricing.batch.max-size:500}") int maxQueueSize
    ) {
        int threads = Math.max(1, poolSize);
        this.batchExecutor = new ThreadPoolExecutor(
                threads,
                threads,
                60L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(Math.max(10, maxQueueSize)),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
        return this.batchExecutor;
    }

    @PreDestroy
    public void shutdownExecutor() {
        if (batchExecutor != null) {
            batchExecutor.shutdown();
        }
    }
}

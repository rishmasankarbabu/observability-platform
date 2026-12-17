package com.observabilityplatform.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class HealthCheckHttpConfiguration {

    @Bean
    RestClient healthCheckRestClient(
            RestClient.Builder builder,
            @Value("${health-check.request-timeout:5s}") Duration requestTimeout) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(requestTimeout);
        requestFactory.setReadTimeout(requestTimeout);
        return builder.requestFactory(requestFactory).build();
    }
}

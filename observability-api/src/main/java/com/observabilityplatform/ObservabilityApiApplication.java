package com.observabilityplatform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ObservabilityApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ObservabilityApiApplication.class, args);
    }
}

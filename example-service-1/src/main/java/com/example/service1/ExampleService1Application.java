package com.example.service1;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Example Service 1 - generates simulated logs for demonstration.
 */
@SpringBootApplication
@EnableScheduling
public class ExampleService1Application {

    public static void main(String[] args) {
        SpringApplication.run(ExampleService1Application.class, args);
    }
}

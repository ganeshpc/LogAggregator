package com.example.service2;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Example Service 2 - payment processing simulator generating logs.
 */
@SpringBootApplication
@EnableScheduling
public class ExampleService2Application {

    public static void main(String[] args) {
        SpringApplication.run(ExampleService2Application.class, args);
    }
}

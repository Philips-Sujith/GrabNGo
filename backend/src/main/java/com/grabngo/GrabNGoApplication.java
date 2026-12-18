package com.grabngo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class GrabNGoApplication {

    public static void main(String[] args) {
        SpringApplication.run(GrabNGoApplication.class, args);
    }
}

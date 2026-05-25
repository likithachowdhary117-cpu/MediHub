package com.meplus.order;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MePlusOrderApplication {
    public static void main(String[] args) {
        SpringApplication.run(MePlusOrderApplication.class, args);
    }
}

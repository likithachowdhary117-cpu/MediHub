package com.meplus.inventory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MePlusInventoryApplication {
    public static void main(String[] args) {
        SpringApplication.run(MePlusInventoryApplication.class, args);
    }
}

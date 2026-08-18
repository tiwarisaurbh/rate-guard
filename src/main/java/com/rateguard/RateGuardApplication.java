package com.rateguard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class RateGuardApplication {
        public static void main(String[] args) {
            SpringApplication.run(RateGuardApplication.class, args);
        }
    }


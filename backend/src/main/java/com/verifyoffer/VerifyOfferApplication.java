package com.verifyoffer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class VerifyOfferApplication {
    public static void main(String[] args) {
        SpringApplication.run(VerifyOfferApplication.class, args);
    }
}

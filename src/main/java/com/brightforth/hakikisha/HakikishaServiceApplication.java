package com.brightforth.hakikisha;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class HakikishaServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(HakikishaServiceApplication.class, args);
    }
}

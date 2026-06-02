package com.gubee.stock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class StockReconciliationApplication {

    public static void main(String[] args) {
        SpringApplication.run(StockReconciliationApplication.class, args);
    }
}

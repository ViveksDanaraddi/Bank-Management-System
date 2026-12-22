package com.aizen.Bank_Management_Practice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BankManagementPracticeApplication {
    public static void main(String[] args) throws Exception {
        if (System.getenv("BANK_DB_URL") == null && System.getProperty("spring.datasource.url") == null) {
            LocalDatabase.start();
        }
        SpringApplication.run(BankManagementPracticeApplication.class, args);
    }
}

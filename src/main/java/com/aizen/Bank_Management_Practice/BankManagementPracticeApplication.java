package com.aizen.Bank_Management_Practice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BankManagementPracticeApplication {
    public static void main(String[] args) throws Exception {
        if (System.getenv("BANK_DB_URL") == null && System.getProperty("spring.datasource.url") == null) {
            LocalDatabase.start();
        } else if (Boolean.getBoolean("bank.showcase")) {
            throw new IllegalStateException("Showcase requires an isolated local database.");
        }
        var context = SpringApplication.run(BankManagementPracticeApplication.class, args);
        if (Boolean.getBoolean("bank.open") && java.awt.Desktop.isDesktopSupported()) {
            try {
                String port = context.getEnvironment().getProperty("local.server.port","8081");
                java.awt.Desktop.getDesktop().browse(java.net.URI.create("http://127.0.0.1:" + port + "/"));
            } catch (Exception ex) {
                System.out.println("Open the Bank address in your browser.");
            }
        }
        if (Boolean.getBoolean("bank.test") && Boolean.getBoolean("bank.exitOnInput")) {
            System.in.read();
            context.close();
            System.exit(0);
        }
    }
}

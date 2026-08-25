package com.example.banking;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import javax.sql.DataSource;
import java.sql.Connection;

@SpringBootApplication
public class BankingAppApplication {

    private static final Logger log = LoggerFactory.getLogger(BankingAppApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(BankingAppApplication.class, args);
    }

    @Bean
    public CommandLineRunner checkDatabaseConnection(DataSource dataSource) {
        return args -> {
            try (Connection connection = dataSource.getConnection()) {
                log.info("================================================================================");
                log.info(">>> DATABASE CONNECTION SUCCESSFUL! <<<");
                log.info("Database URL: {}", connection.getMetaData().getURL());
                log.info("Database Catalog: {}", connection.getCatalog());
                log.info("Database Product: {} {}", connection.getMetaData().getDatabaseProductName(), connection.getMetaData().getDatabaseProductVersion());
                log.info("================================================================================");
            } catch (Exception e) {
                log.error(">>> FAILED TO CONNECT TO DATABASE: {}", e.getMessage(), e);
            }
        };
    }
}

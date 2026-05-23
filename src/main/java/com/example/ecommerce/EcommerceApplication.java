package com.example.ecommerce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.transaction.annotation.EnableTransactionManagement;

// FIX: @EnableTransactionManagement ensures @Transactional on service methods is
// processed correctly. Spring Boot's autoconfiguration usually enables this, but
// declaring it explicitly is safer when using custom TransactionManager beans.
@SpringBootApplication
@EnableTransactionManagement
public class EcommerceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EcommerceApplication.class, args);
    }
}

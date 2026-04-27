package com.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Main entry point for the Payment Application.
 *
 * @EnableAsync activates Spring's asynchronous method execution capability,
 * allowing payment processing to run in a dedicated thread pool.
 */
@SpringBootApplication
@EnableAsync
public class PaymentApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentApplication.class, args);
        System.out.println("""
                ┌─────────────────────────────────────────┐
                │   Payment App Started Successfully 🚀   │
                │   Port: 9090                            │
                │   DB:   MySQL (payment_db)              │
                │   OOP:  Encapsulation + Abstraction +   │
                │         Polymorphism + Composition      │
                │   Threading: Async ExecutorService      │
                └─────────────────────────────────────────┘
                """);
    }
}

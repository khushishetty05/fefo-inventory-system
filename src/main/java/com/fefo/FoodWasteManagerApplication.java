package com.fefo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * FoodWasteManagerApplication
 * ─────────────────────────────────────────────────────────────────
 * The entry point for the Spring Boot application.
 *
 * @SpringBootApplication is a convenience annotation that combines:
 *   • @Configuration      – marks this class as a source of bean definitions
 *   • @EnableAutoConfiguration – tells Spring Boot to auto-configure beans
 *                                 based on the JARs on the classpath
 *   • @ComponentScan      – scans this package and all sub-packages for
 *                           @Component, @Service, @Repository, @Controller
 */
@SpringBootApplication
public class FoodWasteManagerApplication {

    public static void main(String[] args) {
        // Launches the embedded Tomcat server and wires up the Spring context.
        SpringApplication.run(FoodWasteManagerApplication.class, args);
    }
}

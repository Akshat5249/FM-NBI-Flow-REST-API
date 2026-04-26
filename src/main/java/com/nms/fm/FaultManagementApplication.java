package com.nms.fm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main entry point for the Fault Management NBI Flow REST API.
 * Enables scheduling for the FaultSimulator component.
 */
@SpringBootApplication
@EnableScheduling
public class FaultManagementApplication {

    public static void main(String[] args) {
        SpringApplication.run(FaultManagementApplication.class, args);
        System.out.println("""
                
                ╔══════════════════════════════════════════════════════╗
                ║      Fault Management NBI Flow REST API              ║
                ║      Spring Boot Application Started Successfully    ║
                ║                                                      ║
                ║  Swagger UI  → http://localhost:8080/swagger-ui.html ║
                ║  H2 Console  → http://localhost:8080/h2-console      ║
                ║  API Base    → http://localhost:8080/api/faults      ║
                ╚══════════════════════════════════════════════════════╝
                """);
    }
}

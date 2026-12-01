package com.conectauce.shared.interfaces.rest;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    public record HealthResponse(String application, String status, String version) {
    }

    @GetMapping
    public HealthResponse health() {
        return new HealthResponse("ConectaUCE API", "UP", "0.1.0");
    }
}

package com.nexus.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(excludeName = {
        "org.springframework.boot.security.reactive.autoconfigure.ReactiveSecurityAutoConfiguration",
        "org.springframework.boot.security.oauth2.server.resource.reactive.autoconfigure.ReactiveOAuth2ResourceServerAutoConfiguration"
})
public class ApiGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}

package com.recurringflex.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

import java.util.Map;

import static org.springframework.web.reactive.function.server.RequestPredicates.GET;

@SpringBootApplication
@EnableDiscoveryClient
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }

    @Bean
    public RouterFunction<ServerResponse> rootRoute() {
        return RouterFunctions.route(GET("/"), request ->
                ServerResponse.ok().bodyValue(Map.of(
                        "status", "UP",
                        "service", "RecurringFlex API Gateway",
                        "message", "Backend microservices are running. Access the frontend app or /api endpoints."
                ))
        );
    }
}
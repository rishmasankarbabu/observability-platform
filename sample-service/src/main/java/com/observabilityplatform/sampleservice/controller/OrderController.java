package com.observabilityplatform.sampleservice.controller;

import com.observabilityplatform.sampleservice.dto.OrderResponse;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final List<OrderResponse> SAMPLE_ORDERS = List.of(
            new OrderResponse(1001L, "Wireless Mouse", 2, "SHIPPED"),
            new OrderResponse(1002L, "USB-C Dock", 1, "PROCESSING"),
            new OrderResponse(1003L, "Laptop Stand", 1, "DELIVERED")
    );

    private final ObservationRegistry observationRegistry;

    public OrderController(ObservationRegistry observationRegistry) {
        this.observationRegistry = observationRegistry;
    }

    @GetMapping
    public List<OrderResponse> getOrders() {
        return Observation.createNotStarted("orders.fetch", observationRegistry)
                .observe(() -> SAMPLE_ORDERS);
    }
}

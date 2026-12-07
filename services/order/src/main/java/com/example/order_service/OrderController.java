package com.example.order_service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import java.util.*;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderRepository repo;
    private final RestClient http = RestClient.create();

    @Value("${cart.service.url}")
    private String cartUrl;

    @Value("${catalog.service.url}")
    private String catalogUrl;

    public OrderController(OrderRepository repo) {
        this.repo = repo;
    }

    @PostMapping("/{userId}")
    public ResponseEntity<?> checkout(@PathVariable String userId) {
        // 1. Read the cart
        Map<String, Object> cart = http.get()
                .uri(cartUrl + "/cart/" + userId)
                .retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {});

        if (cart == null || cart.isEmpty()) {
            return ResponseEntity.badRequest().body("Cart is empty");
        }

        // 2. Reserve stock for each item
        List<String> reserved = new ArrayList<>();
        for (Map.Entry<String, Object> e : cart.entrySet()) {
            int qty = Integer.parseInt(e.getValue().toString());
            try {
                http.post()
                        .uri(catalogUrl + "/products/" + e.getKey() + "/reserve")
                        .body(Map.of("quantity", qty))
                        .retrieve()
                        .toBodilessEntity();
                reserved.add(e.getKey() + ":" + qty);
            } catch (Exception ex) {
                // NOTE: earlier items stay reserved. We'll discuss releasing them later.
                return ResponseEntity.status(409)
                        .body("Could not reserve product " + e.getKey());
            }
        }

        // 3. Save the order
        Order order = new Order();
        order.setUserId(userId);
        order.setItems(String.join(",", reserved));
        order.setStatus("CONFIRMED");
        repo.save(order);

        // 4. Clear the cart
        http.delete().uri(cartUrl + "/cart/" + userId).retrieve().toBodilessEntity();

        return ResponseEntity.ok(order);
    }

    @GetMapping("/{userId}")
    public List<Order> list(@PathVariable String userId) {
        return repo.findByUserId(userId);
    }
}
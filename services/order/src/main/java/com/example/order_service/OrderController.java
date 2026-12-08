package com.example.order_service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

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
        Map<String, Object> cart = http.get()
                .uri(cartUrl + "/cart/" + userId)
                .retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {});

        if (cart == null || cart.isEmpty()) {
            return ResponseEntity.badRequest().body("Cart is empty");
        }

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
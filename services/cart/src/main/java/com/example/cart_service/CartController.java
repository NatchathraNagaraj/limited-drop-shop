package com.example.cart_service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/cart")
public class CartController {

    private final StringRedisTemplate redis;

    public CartController(StringRedisTemplate redis) {
        this.redis = redis;
    }

    private String key(String userId) {
        return "cart:" + userId;
    }

    // Each user's cart is a Redis hash: field = productId, value = quantity
    @GetMapping("/{userId}")
    public Map<Object, Object> getCart(@PathVariable String userId) {
        return new HashMap<>(redis.opsForHash().entries(key(userId)));
    }

    @PostMapping("/{userId}/items")
    public Map<Object, Object> addItem(@PathVariable String userId, @RequestBody CartItem item) {
        redis.opsForHash().increment(key(userId), String.valueOf(item.getProductId()), item.getQuantity());
        return new HashMap<>(redis.opsForHash().entries(key(userId)));
    }

    @DeleteMapping("/{userId}")
    public void clear(@PathVariable String userId) {
        redis.delete(key(userId));
    }
}
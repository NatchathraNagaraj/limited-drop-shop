package com.example.cart_service;

import java.util.HashMap;
import java.util.Map;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
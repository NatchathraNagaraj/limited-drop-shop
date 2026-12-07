package com.example.catalog_service;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
@RestController 
public class CatalogController {
    private final CatalogRepository catalogRepository ;
    public CatalogController(CatalogRepository catalogRepository) {
        this.catalogRepository = catalogRepository;
    }
    @GetMapping("/products")
    public List<Catalog> ProductList() {
        return catalogRepository.findAll();
    }
    @GetMapping("/{id}")
    public ResponseEntity<Catalog> get(@PathVariable Long id) {
            return catalogRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    @PostMapping
    public void put(@RequestBody Catalog catalog) {
        catalogRepository.save(catalog);
    }
     @PostMapping("products/{id}/reserve")
    public ResponseEntity<?> reserve(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        int qty = body.getOrDefault("quantity", 1);
        int updated = catalogRepository.reserve(id, qty);

        if (updated == 1) {
            return ResponseEntity.ok("Reserved");
        }
        return ResponseEntity.status(409).body("Not enough stock");
    }
}

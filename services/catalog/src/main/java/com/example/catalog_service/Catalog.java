package com.example.catalog_service;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
@Entity
@Table(name = "products")
public class Catalog {
   @Id 
   @GeneratedValue(strategy = GenerationType.IDENTITY) 
    private Long id;
    @Column (nullable = false)
    private String name;
    private double price;
    private int stock;
    void setId(Long id) { this.id = id; }
    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
}

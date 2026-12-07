package com.example.catalog_service;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.transaction.Transactional;
public interface CatalogRepository extends JpaRepository<Catalog, Long> {
    @Modifying
    @Transactional
    @Query("UPDATE Catalog p SET p.stock = p.stock - :qty WHERE p.id = :id AND p.stock >= :qty")
    int reserve(@Param("id") Long id, @Param("qty") int qty);
}

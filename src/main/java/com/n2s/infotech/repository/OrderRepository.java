package com.n2s.infotech.repository;

import com.n2s.infotech.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    
    List<Order> findByBuyerIdOrderByCreatedAtDesc(Long buyerId);
    
    Optional<Order> findByOrderNumber(String orderNumber);
    
    boolean existsByOrderNumber(String orderNumber);
    
    // Recherche pour vendeurs - commandes contenant leurs listings
    @Query("SELECT DISTINCT o FROM Order o " +
           "JOIN o.items oi " +
           "JOIN oi.listing l " +
           "WHERE l.seller.id = :sellerId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(CAST(o.orderNumber AS string)) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "ORDER BY o.createdAt DESC")
    List<Order> findBySellerIdAndOptionalSearch(
        @Param("sellerId") Long sellerId,
        @Param("search") String search
    );
    
    // Recherche admin - toutes les commandes avec filtres
    @Query("SELECT o FROM Order o " +
           "WHERE (:search IS NULL OR :search = '' OR LOWER(CAST(o.orderNumber AS string)) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:status IS NULL OR :status = '' OR o.status = :status) " +
           "ORDER BY o.createdAt DESC")
    List<Order> findWithFilters(
        @Param("search") String search,
        @Param("status") String status
    );
}


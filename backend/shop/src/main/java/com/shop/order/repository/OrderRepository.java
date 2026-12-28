package com.shop.order.repository;

import com.shop.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByUserIdAndRequestId(Long userId, UUID requestId);

    // "join fetch" aduce comenzile și produsele într-un singur query, nu câte unul pentru fiecare comandă (N+1)
    @Query("""
            select distinct o from Order o
            left join fetch o.items i
            left join fetch i.product
            where o.user.username = :username
            order by o.createdAt desc, o.id desc
            """)
    List<Order> findHistory(String username);
}

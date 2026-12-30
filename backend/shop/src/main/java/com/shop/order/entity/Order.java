package com.shop.order.entity;

import com.shop.auth.entity.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
// Nu @Data: Order și OrderItem se referă reciproc, iar toString()/hashCode() ar intra în buclă infinită
@Getter
@Setter
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Cine a făcut comanda
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    private BigDecimal totalPrice;

    // Identifică o încercare de checkout; unic per utilizator (vezi V7)
    private UUID requestId;

    private LocalDateTime createdAt = LocalDateTime.now();

    // Relația cu produsele din comandă
    // Cascade ALL înseamnă că dacă salvăm comanda, se salvează automat și item-urile
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<OrderItem> items = new ArrayList<>();
}
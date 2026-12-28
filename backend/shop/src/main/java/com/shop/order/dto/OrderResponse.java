package com.shop.order.dto;

import com.shop.order.entity.Order;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

/** What the client sees. Entities are not returned: Order contains User, which contains the password hash. */
public record OrderResponse(Long id, Instant createdAt, BigDecimal totalPrice, List<Item> items) {

    public record Item(Long productId, String productName, Integer quantity, BigDecimal price) {}

    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                // The column has no time zone; an Instant lets the browser show local time correctly.
                order.getCreatedAt().atZone(ZoneId.systemDefault()).toInstant(),
                order.getTotalPrice(),
                order.getItems().stream()
                        .map(i -> new Item(i.getProduct().getId(), i.getProduct().getName(),
                                i.getQuantity(), i.getPrice()))
                        .toList());
    }
}

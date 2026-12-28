package com.shop.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

// @Valid inside the list is what makes Spring check each item, not only the list itself.
public record OrderRequest(
        @NotEmpty(message = "Coșul este gol.")
        List<@NotNull(message = "Produsul este obligatoriu.") @Valid OrderItemRequest> items
) {}

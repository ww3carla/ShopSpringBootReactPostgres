package com.shop.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * @param requestId     optional; the same id sent again returns the first order instead of creating another
 * @param expectedTotal optional; the total the customer confirmed. It is only compared, never used as a price
 */
public record OrderRequest(
        // @Valid inside the list is what makes Spring check each item, not only the list itself.
        @NotEmpty(message = "Coșul este gol.")
        List<@NotNull(message = "Produsul este obligatoriu.") @Valid OrderItemRequest> items,
        UUID requestId,
        BigDecimal expectedTotal
) {}

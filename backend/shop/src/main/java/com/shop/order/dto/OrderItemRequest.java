package com.shop.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderItemRequest(
        @NotNull(message = "Produsul este obligatoriu.")
        Long productId,

        @NotNull(message = "Cantitatea este obligatorie.")
        @Positive(message = "Cantitatea trebuie să fie cel puțin 1.")
        Integer quantity
) {}

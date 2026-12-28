package com.shop.catalog.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

// The limits match the columns of the products table.
public record ProductDto(
        Long id,

        @NotBlank(message = "Numele produsului este obligatoriu.")
        @Size(max = 100, message = "Numele produsului poate avea cel mult 100 de caractere.")
        String name,

        @NotNull(message = "Prețul este obligatoriu.")
        @Positive(message = "Prețul trebuie să fie mai mare decât 0.")
        @Digits(integer = 8, fraction = 2, message = "Prețul poate avea cel mult 8 cifre și 2 zecimale.")
        BigDecimal price,

        @NotNull(message = "Stocul este obligatoriu.")
        @PositiveOrZero(message = "Stocul nu poate fi negativ.")
        Integer stock,

        @Size(max = 512, message = "Adresa imaginii poate avea cel mult 512 caractere.")
        String imageUrl
) {}

package com.kroma.ecommerce.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * DTO de entrada para agregar un producto al carrito.
 */
public record CarritoRequest(

        @NotBlank(message = "Debes indicar el producto.")
        String productoId,

        @Min(value = 1, message = "La cantidad debe ser al menos 1.")
        int cantidad,

        String tonoSeleccionado,

        String hexTono
) {
}

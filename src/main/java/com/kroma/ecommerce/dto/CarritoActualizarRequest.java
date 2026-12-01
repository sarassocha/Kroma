package com.kroma.ecommerce.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * DTO de entrada para actualizar la cantidad de un item del carrito.
 * cantidad = 0 elimina el item; por eso no se exige @Min(1).
 */
public record CarritoActualizarRequest(

        @NotBlank(message = "Debes indicar el producto.")
        String productoId,

        String tonoSeleccionado,

        @Min(value = 0, message = "La cantidad no puede ser negativa.")
        int cantidad
) {
}

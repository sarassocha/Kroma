package com.kroma.ecommerce.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para el inicio de sesion (web y API).
 * Reemplaza el Map<String,Object> crudo: si el cuerpo viene malformado
 * o incompleto, se responde 400 con el detalle en lugar de un 500.
 */
public record LoginRequest(

        @NotBlank(message = "El correo es obligatorio.")
        @Email(message = "El correo no tiene un formato valido.")
        String correo,

        @NotBlank(message = "La contrasena es obligatoria.")
        @Size(min = 6, message = "La contrasena debe tener al menos 6 caracteres.")
        String password,

        boolean modoAdmin
) {
}

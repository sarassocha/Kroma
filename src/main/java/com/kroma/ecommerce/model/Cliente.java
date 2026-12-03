package com.kroma.ecommerce.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.util.List;

@Entity
@DiscriminatorValue("cliente")
public class Cliente extends Usuario {

    private String cedula = "";
    private String telefono = "";
    private String direccion = "";
    private String ciudad = "Bogotá";
    private String departamento = "Cundinamarca";

    public Cliente() {
        super();
        setRol("cliente");
    }

    public Cliente(String nombre, String correo, String cedula, String telefono,
                   String direccion, String ciudad, String departamento) {
        super(nombre, correo, "cliente");
        this.cedula = cedula != null ? cedula.trim() : "";
        this.telefono = telefono != null ? telefono.trim() : "";
        this.direccion = direccion != null ? direccion.trim() : "";
        this.ciudad = (ciudad != null && !ciudad.isBlank()) ? ciudad.trim() : "Bogotá";
        this.departamento = (departamento != null && !departamento.isBlank()) ? departamento.trim() : "Cundinamarca";
    }

    public String getCedula() { return cedula; }
    public void setCedula(String cedula) { this.cedula = cedula; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }

    public String getDepartamento() { return departamento; }
    public void setDepartamento(String departamento) { this.departamento = departamento; }

    @Override
    public List<String> getPermisos() {
        return List.of(
                "ver_catalogo",
                "gestionar_carrito",
                "realizar_compra",
                "solicitar_garantia_tono",
                "ver_mis_pedidos"
        );
    }

    @Override
    public String getPanelRuta() {
        return "/mis-pedidos";
    }
}

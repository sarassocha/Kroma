package com.kroma.ecommerce.dto;

import java.util.List;

import com.kroma.ecommerce.service.ProductoService;

/**
 * Datos del formulario de alta/edicion de producto del panel.
 *
 * Reemplaza los quince @RequestParam sueltos que antes recibian
 * agregarProductoWeb y editarProductoWeb en AdminController.
 */
public class ProductoForm {

    private String codigo;
    private String nombre;
    private String descripcionCorta;
    private String descripcionIngredientes;
    private String categoria;
    private String linea = "Skin-First Nude";
    private long precio;
    private long precioAnterior;
    private int stock;
    private List<String> tipoPiel = List.of("Todo tipo");
    private String gamaTono = "Universal";
    private String paletaTonos = "";
    private String imagenUrl = "/images/product-showcase.jpg";
    private boolean destacado;
    private boolean certificacionCrueltyFree;

    public ProductoService.CamposProducto aCampos() {
        return new ProductoService.CamposProducto(
                codigo, nombre, descripcionCorta, descripcionIngredientes,
                categoria, linea, precio, precioAnterior, stock,
                tipoPiel, gamaTono, paletaTonos, imagenUrl,
                destacado, certificacionCrueltyFree);
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcionCorta() { return descripcionCorta; }
    public void setDescripcionCorta(String descripcionCorta) { this.descripcionCorta = descripcionCorta; }

    public String getDescripcionIngredientes() { return descripcionIngredientes; }
    public void setDescripcionIngredientes(String descripcionIngredientes) { this.descripcionIngredientes = descripcionIngredientes; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getLinea() { return linea; }
    public void setLinea(String linea) { this.linea = linea; }

    public long getPrecio() { return precio; }
    public void setPrecio(long precio) { this.precio = precio; }

    public long getPrecioAnterior() { return precioAnterior; }
    public void setPrecioAnterior(long precioAnterior) { this.precioAnterior = precioAnterior; }

    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }

    public List<String> getTipoPiel() { return tipoPiel; }
    public void setTipoPiel(List<String> tipoPiel) {
        this.tipoPiel = (tipoPiel != null && !tipoPiel.isEmpty()) ? tipoPiel : List.of("Todo tipo");
    }

    public String getGamaTono() { return gamaTono; }
    public void setGamaTono(String gamaTono) { this.gamaTono = gamaTono != null ? gamaTono : "Universal"; }

    public String getPaletaTonos() { return paletaTonos; }
    public void setPaletaTonos(String paletaTonos) { this.paletaTonos = paletaTonos != null ? paletaTonos : ""; }

    public String getImagenUrl() { return imagenUrl; }
    public void setImagenUrl(String imagenUrl) {
        this.imagenUrl = (imagenUrl != null && !imagenUrl.isBlank()) ? imagenUrl : "/images/product-showcase.jpg";
    }

    public boolean isDestacado() { return destacado; }
    public void setDestacado(boolean destacado) { this.destacado = destacado; }

    public boolean isCertificacionCrueltyFree() { return certificacionCrueltyFree; }
    public void setCertificacionCrueltyFree(boolean certificacionCrueltyFree) { this.certificacionCrueltyFree = certificacionCrueltyFree; }
}

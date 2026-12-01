package com.kroma.ecommerce.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.kroma.ecommerce.exception.RecursoNoEncontradoException;
import com.kroma.ecommerce.model.Producto;
import com.kroma.ecommerce.model.repository.ProductoRepository;

/**
 * Reglas del catalogo de productos.
 *
 * Concentra el parseo de la paleta de tonos, el mapeo desde el JSON del
 * administrador y el CRUD. Antes esta logica estaba repartida entre
 * AdminController y sus metodos privados llenarProducto / aplicarDesdeMapa.
 */
@Service
public class ProductoService {

    private static final String HEX_POR_DEFECTO = "#E8B4A0";
    private static final String IMAGEN_POR_DEFECTO = "/images/product-showcase.jpg";

    private final ProductoRepository productoRepo;

    public ProductoService(ProductoRepository productoRepo) {
        this.productoRepo = productoRepo;
    }

    // ------------------------------------------------------------- consulta

    public List<Producto> catalogoActivo() {
        return productoRepo.findByActivoTrueOrderByDestacadoDescFechaCreacionDesc();
    }

    public List<Producto> todos() {
        return productoRepo.findAllByOrderByFechaCreacionDesc();
    }

    public Producto buscar(String id) {
        return productoRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado."));
    }

    public long contarStockBajo(int umbral) {
        return todos().stream().filter(p -> p.getStock() <= umbral).count();
    }

    // --------------------------------------------------------------- comandos

    /** Crea un producto desde los campos del formulario web y lo valida. */
    public Producto crear(CamposProducto campos) {
        Producto prod = new Producto();
        aplicarCampos(prod, campos);
        prod.validar();
        return productoRepo.save(prod);
    }

    /** Actualiza un producto existente desde el formulario web. */
    public Producto actualizar(String id, CamposProducto campos) {
        Producto prod = buscar(id);
        aplicarCampos(prod, campos);
        prod.validar();
        return productoRepo.save(prod);
    }

    /** Crea un producto desde el JSON del panel (solo cambia los campos presentes). */
    public Producto crearDesdeMapa(Map<String, Object> body) {
        Producto prod = new Producto();
        aplicarDesdeMapa(prod, body);
        prod.validar();
        return productoRepo.save(prod);
    }

    /** Actualizacion parcial desde el JSON del panel. */
    public Producto actualizarDesdeMapa(String id, Map<String, Object> body) {
        Producto prod = buscar(id);
        aplicarDesdeMapa(prod, body);
        prod.validar();
        return productoRepo.save(prod);
    }

    /** Elimina un producto y devuelve su nombre (para el mensaje de confirmacion). */
    public String eliminar(String id) {
        Producto prod = buscar(id);
        String nombre = prod.getNombre();
        productoRepo.deleteById(id);
        return nombre;
    }

    // ---------------------------------------------------------------- apoyo

    private void aplicarCampos(Producto prod, CamposProducto c) {
        prod.setCodigo(c.codigo());
        prod.setNombre(c.nombre());
        prod.setDescripcionCorta(c.descripcionCorta());
        prod.setDescripcionIngredientes(c.descripcionIngredientes());
        prod.setCategoria(c.categoria());
        prod.setLinea(c.linea());
        prod.setPrecio(c.precio());
        prod.setPrecioAnterior(c.precioAnterior());
        prod.setStock(c.stock());
        prod.setTipoPiel(c.tipoPiel());
        prod.setGamaTono(c.gamaTono());
        prod.setPaletaTonos(parsearPaleta(c.paletaTonos()));
        prod.setImagenUrl(c.imagenUrl());
        prod.setDestacado(c.destacado());
        prod.setCertificacionCrueltyFree(c.certificacionCrueltyFree());
        prod.setLibreDeAbrasivos(true);
    }

    /** Aplica solo las claves presentes en el JSON, para permitir actualizaciones parciales. */
    private void aplicarDesdeMapa(Producto prod, Map<String, Object> body) {
        if (body.containsKey("codigo")) prod.setCodigo(String.valueOf(body.get("codigo")));
        if (body.containsKey("nombre")) prod.setNombre(String.valueOf(body.get("nombre")));
        if (body.containsKey("descripcionCorta")) prod.setDescripcionCorta(String.valueOf(body.get("descripcionCorta")));
        if (body.containsKey("descripcionIngredientes")) prod.setDescripcionIngredientes(String.valueOf(body.get("descripcionIngredientes")));
        if (body.containsKey("categoria")) prod.setCategoria(String.valueOf(body.get("categoria")));
        if (body.containsKey("linea")) prod.setLinea(String.valueOf(body.get("linea")));
        if (body.containsKey("precio")) prod.setPrecio(Long.parseLong(String.valueOf(body.get("precio"))));
        if (body.containsKey("precioAnterior")) prod.setPrecioAnterior(Long.parseLong(String.valueOf(body.get("precioAnterior"))));
        if (body.containsKey("stock")) prod.setStock(Integer.parseInt(String.valueOf(body.get("stock"))));
        if (body.containsKey("gamaTono")) prod.setGamaTono(String.valueOf(body.get("gamaTono")));
        if (body.containsKey("imagenUrl")) prod.setImagenUrl(String.valueOf(body.get("imagenUrl")));
        if (body.containsKey("destacado")) prod.setDestacado(Boolean.parseBoolean(String.valueOf(body.get("destacado"))));
        if (body.containsKey("certificacionCrueltyFree")) prod.setCertificacionCrueltyFree(Boolean.parseBoolean(String.valueOf(body.get("certificacionCrueltyFree"))));
        if (body.containsKey("libreDeAbrasivos")) prod.setLibreDeAbrasivos(Boolean.parseBoolean(String.valueOf(body.get("libreDeAbrasivos"))));
        if (body.get("tipoPiel") instanceof List<?> lista) {
            prod.setTipoPiel(lista.stream().map(String::valueOf).toList());
        }
        if (body.containsKey("paletaTonos")) {
            prod.setPaletaTonos(parsearPaleta(String.valueOf(body.get("paletaTonos"))));
        }
    }

    /**
     * Convierte "Nombre|#RRGGBB|Subtono, ..." en la lista de tonos del producto.
     * Si el hex no es valido se usa el color por defecto en lugar de fallar:
     * un color mal escrito no debe impedir guardar el producto.
     */
    public static List<Producto.TonoSwatch> parsearPaleta(String raw) {
        if (raw == null || raw.isBlank()) {
            return new ArrayList<>();
        }
        List<Producto.TonoSwatch> lista = new ArrayList<>();
        for (String bloque : raw.split(",")) {
            String trimmed = bloque.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String[] partes = trimmed.split("\\|");
            String nombreTono = partes[0].trim();
            String hex = partes.length > 1 && partes[1].trim().matches("^#[0-9A-Fa-f]{6}$")
                    ? partes[1].trim()
                    : HEX_POR_DEFECTO;
            String subtono = partes.length > 2 ? partes[2].trim() : "Neutro";
            lista.add(new Producto.TonoSwatch(nombreTono, hex, subtono));
        }
        return lista;
    }

    /** Metricas del dashboard administrativo. */
    public Map<String, Object> metricas(List<com.kroma.ecommerce.model.Pedido> pedidos,
                                        List<com.kroma.ecommerce.model.GarantiaTono> garantias) {
        Map<String, Object> m = new HashMap<>();
        m.put("ingresosTotales", pedidos.stream().mapToLong(com.kroma.ecommerce.model.Pedido::getTotal).sum());
        m.put("stockBajo", contarStockBajo(10));
        m.put("garantiasPendientes", garantias.stream()
                .filter(g -> "Pendiente".equals(g.getEstadoSolicitud())).count());
        return m;
    }

    /**
     * Campos editables de un producto tal como llegan del formulario web.
     * Evita el metodo con 15 parametros que tenia el controlador.
     */
    public record CamposProducto(
            String codigo,
            String nombre,
            String descripcionCorta,
            String descripcionIngredientes,
            String categoria,
            String linea,
            long precio,
            long precioAnterior,
            int stock,
            List<String> tipoPiel,
            String gamaTono,
            String paletaTonos,
            String imagenUrl,
            boolean destacado,
            boolean certificacionCrueltyFree
    ) {
    }
}

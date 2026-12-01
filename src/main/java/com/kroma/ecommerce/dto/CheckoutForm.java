package com.kroma.ecommerce.dto;

import com.kroma.ecommerce.service.PedidoService;

/**
 * Formulario de checkout.
 *
 * Reemplaza los once parametros sueltos (@RequestParam) que antes recibia
 * PedidoController.confirmarPedido. Spring lo enlaza solo desde el formulario
 * y el controlador lo traduce a PedidoService.DatosCheckout.
 */
public class CheckoutForm {

    private String nombre;
    private String cedula;
    private String correo;
    private String telefono;
    private String direccion;
    private String ciudad;
    private String departamento;
    private String notas;
    private String metodoPago;
    private String tipoEmpaqueSostenible;
    private boolean aceptoLey1480;

    public PedidoService.DatosCheckout aDatos() {
        return new PedidoService.DatosCheckout(
                nombre, cedula, correo, telefono,
                direccion, ciudad, departamento,
                notas != null ? notas : "",
                metodoPago, tipoEmpaqueSostenible, aceptoLey1480);
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCedula() { return cedula; }
    public void setCedula(String cedula) { this.cedula = cedula; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }

    public String getDepartamento() { return departamento; }
    public void setDepartamento(String departamento) { this.departamento = departamento; }

    public String getNotas() { return notas; }
    public void setNotas(String notas) { this.notas = notas; }

    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }

    public String getTipoEmpaqueSostenible() { return tipoEmpaqueSostenible; }
    public void setTipoEmpaqueSostenible(String tipoEmpaqueSostenible) { this.tipoEmpaqueSostenible = tipoEmpaqueSostenible; }

    public boolean isAceptoLey1480() { return aceptoLey1480; }
    public void setAceptoLey1480(boolean aceptoLey1480) { this.aceptoLey1480 = aceptoLey1480; }
}

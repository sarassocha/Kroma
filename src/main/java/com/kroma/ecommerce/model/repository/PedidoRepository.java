package com.kroma.ecommerce.model.repository;

import com.kroma.ecommerce.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, String> {
    List<Pedido> findAllByOrderByFechaPedidoDesc();
    List<Pedido> findByClienteIdOrDatosClienteCorreoIgnoreCaseOrderByFechaPedidoDesc(String clienteId, String correo);
    List<Pedido> findByDatosClienteCorreoIgnoreCaseOrderByFechaPedidoDesc(String correo);
}

package com.kroma.ecommerce.model.repository;

import com.kroma.ecommerce.model.GarantiaTono;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GarantiaTonoRepository extends JpaRepository<GarantiaTono, String> {
    List<GarantiaTono> findAllByOrderByFechaSolicitudDesc();
    List<GarantiaTono> findByClienteIdOrCorreoClienteIgnoreCaseOrderByFechaSolicitudDesc(String clienteId, String correo);
    List<GarantiaTono> findByCorreoClienteIgnoreCaseOrderByFechaSolicitudDesc(String correo);
}

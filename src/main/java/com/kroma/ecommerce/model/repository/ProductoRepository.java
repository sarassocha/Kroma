package com.kroma.ecommerce.model.repository;

import com.kroma.ecommerce.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, String> {
    List<Producto> findByActivoTrueOrderByDestacadoDescFechaCreacionDesc();
    List<Producto> findAllByOrderByFechaCreacionDesc();
}

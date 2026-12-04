package com.petsalud.repository;

import com.petsalud.model.Medicamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface MedicamentoRepository extends JpaRepository<Medicamento, Long> {

    List<Medicamento> findAllByOrderByIdMedicamentoAsc();

    List<Medicamento> findByActivoTrueOrderByNombreAsc();

    boolean existsByCodigoSku(String codigoSku);

    @Query("SELECT m FROM Medicamento m WHERE m.activo = true AND (m.stockActual < m.stockMinimo OR m.fechaVencimiento <= :fechaLimite) ORDER BY m.stockActual ASC, m.fechaVencimiento ASC")
    List<Medicamento> findAlertasInventario(@Param("fechaLimite") LocalDate fechaLimite);
}

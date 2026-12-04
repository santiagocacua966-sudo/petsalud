package com.petsalud.repository;

import com.petsalud.model.Cita;
import com.petsalud.model.enums.EstadoCita;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    boolean existsByCodigoCita(String codigoCita);

    List<Cita> findByMascotaPropietarioIdUsuarioOrderByFechaHoraDesc(Long idPropietario);

    List<Cita> findAllByOrderByFechaHoraDesc();

    List<Cita> findByVeterinarioIdUsuarioAndEstadoOrderByFechaHoraAsc(Long idVeterinario, EstadoCita estado);
}

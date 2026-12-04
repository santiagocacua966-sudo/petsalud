package com.petsalud.repository;

import com.petsalud.model.Consulta;
import com.petsalud.model.enums.EstadoConsulta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ConsultaRepository extends JpaRepository<Consulta, Long> {

    boolean existsByCodigoConsulta(String codigoConsulta);

    boolean existsByCitaIdCita(Long idCita);

    List<Consulta> findByVeterinarioIdUsuarioAndEstadoOrderByFechaHoraLlegadaAsc(Long idVeterinario, EstadoConsulta estado);

    List<Consulta> findByVeterinarioIdUsuarioOrderByFechaHoraLlegadaDesc(Long idVeterinario);
}

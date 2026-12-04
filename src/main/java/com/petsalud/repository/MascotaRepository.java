package com.petsalud.repository;

import com.petsalud.model.Mascota;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MascotaRepository extends JpaRepository<Mascota, Long> {

    Optional<Mascota> findByCodigoMascota(String codigoMascota);

    List<Mascota> findByPropietarioIdUsuarioOrderByIdMascotaDesc(Long idPropietario);

    List<Mascota> findAllByOrderByIdMascotaDesc();

    boolean existsByCodigoMascota(String codigoMascota);
}

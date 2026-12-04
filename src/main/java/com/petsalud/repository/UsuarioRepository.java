package com.petsalud.repository;

import com.petsalud.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreo(String correo);

    boolean existsByCorreo(String correo);

    boolean existsByDocumento(String documento);

    @Query("SELECT u FROM Usuario u WHERE u.rol.nombreRol = :nombreRol AND u.activo = true ORDER BY u.nombreCompleto ASC")
    List<Usuario> findActivosByRol(@Param("nombreRol") String nombreRol);

    List<Usuario> findAllByOrderByIdUsuarioAsc();
}

package com.petsalud.controller;

import com.petsalud.model.Usuario;
import com.petsalud.repository.UsuarioRepository;
import com.petsalud.util.Validaciones;
import jakarta.servlet.http.HttpSession;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

/**
 * SDD-04: Gestión de perfil y cambio de contraseña desde el perfil autenticado.
 */
@Controller
public class PerfilController {

    private final UsuarioRepository usuarioRepository;

    public PerfilController(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/perfil")
    public String verPerfil(HttpSession session, Model model) {
        Optional<Usuario> usuario = usuarioActual(session);
        if (usuario.isEmpty()) {
            return cerrarSesion(session);
        }
        model.addAttribute("usuario", usuario.get());
        return "perfil";
    }

    @PostMapping("/perfil")
    @Transactional
    public String actualizarPerfil(@RequestParam(required = false) String nombreCompleto,
                                   @RequestParam(required = false) String telefono,
                                   HttpSession session,
                                   RedirectAttributes redirectAttributes) {
        Optional<Usuario> opt = usuarioActual(session);
        if (opt.isEmpty()) {
            return cerrarSesion(session);
        }
        Usuario usuario = opt.get();
        String nombreLimpio = Validaciones.normalizarEspacios(nombreCompleto);
        String telLimpio = Validaciones.limpiar(telefono);

        if (nombreLimpio.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "El nombre completo no puede estar vacío.");
            return "redirect:/perfil";
        }
        if (!Validaciones.cumple(Validaciones.NOMBRE_PERSONA, nombreLimpio)) {
            redirectAttributes.addFlashAttribute("error", "El nombre completo solo puede tener letras y espacios (mínimo 3 y máximo 120 caracteres).");
            return "redirect:/perfil";
        }
        if (!Validaciones.telefonoValido(telLimpio)) {
            redirectAttributes.addFlashAttribute("error", "El teléfono debe tener solo números (entre 7 y 15 dígitos).");
            return "redirect:/perfil";
        }

        usuario.setNombreCompleto(nombreLimpio);
        usuario.setTelefono(telLimpio);
        usuarioRepository.save(usuario);
        session.setAttribute("nombreUsuario", usuario.getNombreCompleto());

        redirectAttributes.addFlashAttribute("exito", "Datos de perfil actualizados correctamente.");
        return "redirect:/perfil";
    }

    @GetMapping("/perfil/clave")
    public String mostrarCambiarClave() {
        return "cambiar-clave";
    }

    @PostMapping("/perfil/clave")
    @Transactional
    public String cambiarClave(@RequestParam(required = false) String claveActual,
                               @RequestParam(required = false) String claveNueva,
                               @RequestParam(required = false) String confirmarClave,
                               HttpSession session,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        Optional<Usuario> opt = usuarioActual(session);
        if (opt.isEmpty()) {
            return cerrarSesion(session);
        }
        Usuario usuario = opt.get();
        String actual = claveActual == null ? "" : claveActual;
        String nueva = claveNueva == null ? "" : claveNueva;

        if (actual.isEmpty() || nueva.isEmpty()) {
            model.addAttribute("error", "Complete todos los campos.");
            return "cambiar-clave";
        }

        // SDD-04: Verificar clave actual (mensaje exacto del SDD)
        boolean actualCorrecta;
        try {
            actualCorrecta = BCrypt.checkpw(actual, usuario.getPasswordHash());
        } catch (IllegalArgumentException e) {
            actualCorrecta = false;
        }
        if (!actualCorrecta) {
            model.addAttribute("error", "La clave actual es incorrecta");
            return "cambiar-clave";
        }

        if (!Validaciones.cumple(Validaciones.CLAVE, nueva)) {
            model.addAttribute("error", "La nueva contraseña debe tener mínimo 8 caracteres, una mayúscula y un número.");
            return "cambiar-clave";
        }

        if (nueva.equals(actual)) {
            model.addAttribute("error", "La nueva contraseña debe ser diferente de la actual.");
            return "cambiar-clave";
        }

        if (!nueva.equals(confirmarClave)) {
            model.addAttribute("error", "La nueva contraseña y su confirmación no coinciden.");
            return "cambiar-clave";
        }

        usuario.setPasswordHash(BCrypt.hashpw(nueva, BCrypt.gensalt(10)));
        usuarioRepository.save(usuario);

        redirectAttributes.addFlashAttribute("exito", "Contraseña actualizada exitosamente.");
        return "redirect:/perfil";
    }

    private Optional<Usuario> usuarioActual(HttpSession session) {
        Object id = session.getAttribute("idUsuario");
        return id instanceof Long idUsuario ? usuarioRepository.findById(idUsuario) : Optional.empty();
    }

    /** Si el usuario de la sesión ya no existe en la base de datos, se cierra la sesión. */
    private String cerrarSesion(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
}

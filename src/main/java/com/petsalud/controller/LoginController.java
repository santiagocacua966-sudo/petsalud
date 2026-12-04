package com.petsalud.controller;

import com.petsalud.model.Usuario;
import com.petsalud.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

/**
 * SDD-03 y SDD-05: Autenticación con HttpSession + BCrypt y bloqueo de usuarios inactivos.
 */
@Controller
public class LoginController {

    private final UsuarioRepository usuarioRepository;

    public LoginController(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/login")
    public String mostrarLogin(@RequestParam(required = false) String inactivo,
                               HttpSession session,
                               Model model) {
        if (session != null && session.getAttribute("idUsuario") != null) {
            return "redirect:/inicio";
        }
        if ("true".equals(inactivo)) {
            model.addAttribute("error", "Cuenta inactiva, contacte al administrador");
        }
        return "login";
    }

    @PostMapping("/login")
    public String iniciarSesion(@RequestParam(required = false) String correo,
                                @RequestParam(required = false) String clave,
                                HttpSession session,
                                HttpServletRequest request,
                                Model model) {
        String correoLimpio = correo == null ? "" : correo.trim().toLowerCase();
        model.addAttribute("correo", correoLimpio);

        if (correoLimpio.isEmpty() || clave == null || clave.isEmpty()) {
            model.addAttribute("error", "Ingrese su correo y su contraseña.");
            return "login";
        }

        Optional<Usuario> optUsuario = usuarioRepository.findByCorreo(correoLimpio);
        if (optUsuario.isEmpty()) {
            model.addAttribute("error", "Credenciales inválidas. Verifique su correo y contraseña.");
            return "login";
        }

        Usuario usuario = optUsuario.get();
        boolean claveValida;
        try {
            claveValida = BCrypt.checkpw(clave, usuario.getPasswordHash());
        } catch (IllegalArgumentException e) {
            // Hash inválido en la base de datos: se trata como credencial incorrecta
            claveValida = false;
        }

        if (!claveValida) {
            model.addAttribute("error", "Credenciales inválidas. Verifique su correo y contraseña.");
            return "login";
        }

        // SDD-05: Bloqueo de acceso a usuarios inactivos
        if (!usuario.isActivo()) {
            model.addAttribute("error", "Cuenta inactiva, contacte al administrador");
            return "login";
        }

        // SDD-03: Guardar idUsuario y rol en HttpSession (se renueva el id de sesión para evitar fijación de sesión)
        session.invalidate();
        session = request.getSession(true);
        String rol = usuario.getRol().getNombreRol();
        session.setAttribute("idUsuario", usuario.getIdUsuario());
        session.setAttribute("nombreUsuario", usuario.getNombreCompleto());
        session.setAttribute("rol", rol);

        return switch (rol) {
            case "ADMIN" -> "redirect:/admin/usuarios";
            case "RECEPCIONISTA" -> "redirect:/recepcion/mascotas";
            case "AUXILIAR_FARMACIA" -> "redirect:/farmacia/medicamentos";
            case "PROPIETARIO" -> "redirect:/propietario/mascotas";
            default -> "redirect:/inicio";
        };
    }

    @GetMapping("/logout")
    public String cerrarSesionGet(HttpSession session) {
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/login";
    }

    @PostMapping("/logout")
    public String cerrarSesionPost(HttpSession session) {
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/login";
    }
}

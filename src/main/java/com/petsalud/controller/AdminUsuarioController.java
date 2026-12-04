package com.petsalud.controller;

import com.petsalud.model.Rol;
import com.petsalud.model.Usuario;
import com.petsalud.repository.RolRepository;
import com.petsalud.repository.UsuarioRepository;
import com.petsalud.util.Validaciones;
import jakarta.servlet.http.HttpSession;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * SDD-07: CRUD de usuarios y asignación de los 5 roles (sin capa @Service).
 */
@Controller
@RequestMapping("/admin/usuarios")
public class AdminUsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;

    public AdminUsuarioController(UsuarioRepository usuarioRepository, RolRepository rolRepository) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
    }

    @GetMapping
    public String listarUsuarios(Model model) {
        cargarListas(model);
        if (!model.containsAttribute("usuarioForm")) {
            model.addAttribute("usuarioForm", new Usuario());
        }
        return "admin/usuarios";
    }

    @GetMapping("/editar/{id}")
    public String cargarEdicion(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Usuario> opt = usuarioRepository.findById(id);
        if (opt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Usuario no encontrado.");
            return "redirect:/admin/usuarios";
        }
        if (!model.containsAttribute("usuarioForm")) {
            model.addAttribute("usuarioForm", opt.get());
        }
        cargarListas(model);
        return "admin/usuarios";
    }

    @PostMapping("/guardar")
    @Transactional
    public String guardarUsuario(@RequestParam(required = false) Long idUsuario,
                                 @RequestParam(required = false) String documento,
                                 @RequestParam(required = false) String nombreCompleto,
                                 @RequestParam(required = false) String correo,
                                 @RequestParam(required = false) String telefono,
                                 @RequestParam(required = false) Long idRol,
                                 @RequestParam(required = false) String tarjetaProfesional,
                                 @RequestParam(required = false) String clave,
                                 @RequestParam(defaultValue = "false") boolean activo,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        String docLimpio = Validaciones.limpiar(documento);
        String correoLimpio = Validaciones.limpiar(correo).toLowerCase();
        String nombreLimpio = Validaciones.normalizarEspacios(nombreCompleto);
        String telLimpio = Validaciones.limpiar(telefono);
        String tpLimpia = Validaciones.limpiar(tarjetaProfesional).toUpperCase();
        boolean tieneClave = clave != null && !clave.isBlank();

        Rol rol = idRol == null ? null : rolRepository.findById(idRol).orElse(null);

        // Formulario "espejo" para no perder lo escrito si algo falla
        Usuario form = new Usuario();
        form.setIdUsuario(idUsuario);
        form.setDocumento(docLimpio);
        form.setNombreCompleto(nombreLimpio);
        form.setCorreo(correoLimpio);
        form.setTelefono(telLimpio);
        form.setTarjetaProfesional(tpLimpia);
        form.setActivo(activo);
        form.setRol(rol);

        if (rol == null) {
            return rechazar(redirectAttributes, form, "Seleccione un rol válido.");
        }

        String error = RegistroController.validarDatos(docLimpio, nombreLimpio, correoLimpio, telLimpio);
        if (error != null) {
            return rechazar(redirectAttributes, form, error);
        }

        // SDD-07: Si el rol es VETERINARIO y falta la tarjeta profesional, rechazar guardado (mensaje exacto del SDD)
        boolean esVeterinario = "VETERINARIO".equals(rol.getNombreRol());
        if (esVeterinario && tpLimpia.isEmpty()) {
            return rechazar(redirectAttributes, form, "La tarjeta profesional es obligatoria");
        }
        if (esVeterinario && !Validaciones.cumple(Validaciones.TARJETA, tpLimpia)) {
            return rechazar(redirectAttributes, form, "La tarjeta profesional solo admite letras, números y guion (4 a 20 caracteres).");
        }

        // Misma política de contraseña del SDD-01 también para usuarios creados por el administrador
        if (tieneClave && !Validaciones.cumple(Validaciones.CLAVE, clave)) {
            return rechazar(redirectAttributes, form, "La contraseña debe tener mínimo 8 caracteres, al menos una mayúscula y un número.");
        }

        Usuario usuario;
        if (idUsuario == null) {
            // Creación
            if (usuarioRepository.existsByCorreo(correoLimpio) || usuarioRepository.existsByDocumento(docLimpio)) {
                return rechazar(redirectAttributes, form, "El correo o documento ya está registrado");
            }
            if (!tieneClave) {
                return rechazar(redirectAttributes, form, "Para un usuario nuevo debe asignar una contraseña.");
            }
            usuario = new Usuario();
            usuario.setFechaRegistro(LocalDateTime.now());
        } else {
            // Edición
            Optional<Usuario> opt = usuarioRepository.findById(idUsuario);
            if (opt.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Usuario no encontrado.");
                return "redirect:/admin/usuarios";
            }
            usuario = opt.get();
            if (!usuario.getCorreo().equalsIgnoreCase(correoLimpio) && usuarioRepository.existsByCorreo(correoLimpio)) {
                return rechazar(redirectAttributes, form, "Otro usuario ya utiliza ese correo.");
            }
            if (!usuario.getDocumento().equals(docLimpio) && usuarioRepository.existsByDocumento(docLimpio)) {
                return rechazar(redirectAttributes, form, "Otro usuario ya utiliza ese documento.");
            }
            // El administrador conectado no puede bloquearse ni quitarse el rol ADMIN a sí mismo
            if (esUsuarioActual(session, idUsuario)) {
                if (!activo) {
                    return rechazar(redirectAttributes, form, "No puede inactivar su propia cuenta mientras está conectado.");
                }
                if (!"ADMIN".equals(rol.getNombreRol())) {
                    return rechazar(redirectAttributes, form, "No puede quitarse a sí mismo el rol ADMIN.");
                }
            }
        }

        if (tieneClave) {
            usuario.setPasswordHash(BCrypt.hashpw(clave, BCrypt.gensalt(10)));
        }
        usuario.setDocumento(docLimpio);
        usuario.setNombreCompleto(nombreLimpio);
        usuario.setCorreo(correoLimpio);
        usuario.setTelefono(telLimpio);
        usuario.setRol(rol);
        usuario.setTarjetaProfesional(esVeterinario ? tpLimpia : null);
        usuario.setActivo(activo);

        usuarioRepository.save(usuario);
        redirectAttributes.addFlashAttribute("exito", "Usuario " + usuario.getNombreCompleto() + " guardado correctamente.");
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/estado/{id}")
    @Transactional
    public String cambiarEstado(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        Optional<Usuario> opt = usuarioRepository.findById(id);
        if (opt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Usuario no encontrado.");
            return "redirect:/admin/usuarios";
        }
        if (esUsuarioActual(session, id)) {
            redirectAttributes.addFlashAttribute("error", "No puede inactivar su propia cuenta mientras está conectado.");
            return "redirect:/admin/usuarios";
        }
        Usuario usuario = opt.get();
        usuario.setActivo(!usuario.isActivo());
        usuarioRepository.save(usuario);
        redirectAttributes.addFlashAttribute("exito",
                "Estado de " + usuario.getNombreCompleto() + " actualizado a " + (usuario.isActivo() ? "ACTIVO" : "INACTIVO") + ".");
        return "redirect:/admin/usuarios";
    }

    private void cargarListas(Model model) {
        model.addAttribute("usuarios", usuarioRepository.findAllByOrderByIdUsuarioAsc());
        model.addAttribute("roles", rolRepository.findAll());
    }

    private boolean esUsuarioActual(HttpSession session, Long id) {
        return Objects.equals(session.getAttribute("idUsuario"), id);
    }

    /** Devuelve al formulario con el mensaje de error y los datos que el usuario ya había escrito. */
    private String rechazar(RedirectAttributes redirectAttributes, Usuario form, String mensaje) {
        redirectAttributes.addFlashAttribute("error", mensaje);
        redirectAttributes.addFlashAttribute("usuarioForm", form);
        return form.getIdUsuario() == null
                ? "redirect:/admin/usuarios"
                : "redirect:/admin/usuarios/editar/" + form.getIdUsuario();
    }
}

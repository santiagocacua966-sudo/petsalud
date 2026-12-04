package com.petsalud.controller;

import com.petsalud.model.Rol;
import com.petsalud.model.Usuario;
import com.petsalud.repository.RolRepository;
import com.petsalud.repository.UsuarioRepository;
import com.petsalud.util.Validaciones;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

/**
 * SDD-01 y SDD-02: Registro público de propietarios con validación de duplicados y BCrypt.
 */
@Controller
public class RegistroController {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;

    public RegistroController(UsuarioRepository usuarioRepository, RolRepository rolRepository) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
    }

    @GetMapping("/registro")
    public String mostrarFormulario() {
        return "registro";
    }

    @PostMapping("/registro")
    @Transactional
    public String registrarPropietario(@RequestParam(required = false) String documento,
                                       @RequestParam(required = false) String nombreCompleto,
                                       @RequestParam(required = false) String correo,
                                       @RequestParam(required = false) String telefono,
                                       @RequestParam(required = false) String clave,
                                       @RequestParam(required = false) String confirmarClave,
                                       Model model,
                                       RedirectAttributes redirectAttributes) {
        String docLimpio = Validaciones.limpiar(documento);
        String correoLimpio = Validaciones.limpiar(correo).toLowerCase();
        String nombreLimpio = Validaciones.normalizarEspacios(nombreCompleto);
        String telLimpio = Validaciones.limpiar(telefono);
        String claveTxt = clave == null ? "" : clave;

        // Conservar los valores escritos si hay un error (nunca la contraseña)
        model.addAttribute("documento", docLimpio);
        model.addAttribute("nombreCompleto", nombreLimpio);
        model.addAttribute("correo", correoLimpio);
        model.addAttribute("telefono", telLimpio);

        String error = validarDatos(docLimpio, nombreLimpio, correoLimpio, telLimpio);
        if (error != null) {
            model.addAttribute("error", error);
            return "registro";
        }

        // SDD-02: Rechazo de correo o documento duplicado (mensaje exacto del SDD)
        if (usuarioRepository.existsByCorreo(correoLimpio) || usuarioRepository.existsByDocumento(docLimpio)) {
            model.addAttribute("error", "El correo o documento ya está registrado");
            return "registro";
        }

        // SDD-01: Política de contraseña (mín. 8 caracteres, 1 mayúscula y 1 número)
        if (!Validaciones.cumple(Validaciones.CLAVE, claveTxt)) {
            model.addAttribute("error", "La contraseña debe tener mínimo 8 caracteres, al menos una mayúscula y un número.");
            return "registro";
        }

        if (!claveTxt.equals(confirmarClave)) {
            model.addAttribute("error", "La contraseña y su confirmación no coinciden.");
            return "registro";
        }

        Rol rolPropietario = rolRepository.findByNombreRol("PROPIETARIO")
                .orElseThrow(() -> new IllegalStateException("No existe el rol PROPIETARIO en la base de datos."));

        Usuario nuevo = new Usuario();
        nuevo.setDocumento(docLimpio);
        nuevo.setNombreCompleto(nombreLimpio);
        nuevo.setCorreo(correoLimpio);
        nuevo.setTelefono(telLimpio);
        nuevo.setPasswordHash(BCrypt.hashpw(claveTxt, BCrypt.gensalt(10)));
        nuevo.setActivo(true);
        nuevo.setFechaRegistro(LocalDateTime.now());
        nuevo.setRol(rolPropietario);

        usuarioRepository.save(nuevo);

        redirectAttributes.addFlashAttribute("exito", "Registro exitoso");
        redirectAttributes.addFlashAttribute("correo", correoLimpio);
        return "redirect:/login";
    }

    /** Reglas de formato comunes a registro y administración. Devuelve null si todo está bien. */
    static String validarDatos(String documento, String nombre, String correo, String telefono) {
        if (documento.isEmpty() || nombre.isEmpty() || correo.isEmpty()) {
            return "Documento, nombre completo y correo son obligatorios.";
        }
        if (!Validaciones.cumple(Validaciones.DOCUMENTO, documento)) {
            return "El documento debe tener solo números (entre 6 y 15 dígitos).";
        }
        if (!Validaciones.cumple(Validaciones.NOMBRE_PERSONA, nombre)) {
            return "El nombre completo solo puede tener letras y espacios (mínimo 3 y máximo 120 caracteres).";
        }
        if (correo.length() > 120 || !Validaciones.cumple(Validaciones.CORREO, correo)) {
            return "El correo electrónico no tiene un formato válido (ejemplo: nombre@correo.com).";
        }
        if (!Validaciones.telefonoValido(telefono)) {
            return "El teléfono debe tener solo números (entre 7 y 15 dígitos).";
        }
        return null;
    }
}

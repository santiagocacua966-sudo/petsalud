package com.petsalud.controller;

import com.petsalud.model.Mascota;
import com.petsalud.model.Usuario;
import com.petsalud.model.enums.Especie;
import com.petsalud.model.enums.Sexo;
import com.petsalud.repository.MascotaRepository;
import com.petsalud.repository.UsuarioRepository;
import com.petsalud.util.Validaciones;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * SDD-10: Registro de mascotas por Propietario (/propietario/mascotas) o Recepcionista (/recepcion/mascotas).
 */
@Controller
public class MascotaController {

    /** Peso máximo aceptado (un perro gigante ronda los 100 kg; DECIMAL(5,2) admite hasta 999.99). */
    private static final BigDecimal PESO_MAXIMO = new BigDecimal("200");
    /** Edad máxima razonable de una mascota. */
    private static final int EDAD_MAXIMA_ANIOS = 40;

    private final MascotaRepository mascotaRepository;
    private final UsuarioRepository usuarioRepository;

    public MascotaController(MascotaRepository mascotaRepository, UsuarioRepository usuarioRepository) {
        this.mascotaRepository = mascotaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // Vista para PROPIETARIO
    @GetMapping("/propietario/mascotas")
    public String misMascotas(HttpSession session, Model model) {
        Long idPropietario = (Long) session.getAttribute("idUsuario");
        model.addAttribute("mascotas", mascotaRepository.findByPropietarioIdUsuarioOrderByIdMascotaDesc(idPropietario));
        cargarCatalogos(model);
        return "propietario/mascotas";
    }

    @PostMapping("/propietario/mascotas")
    @Transactional
    public String registrarMascotaPropietario(@RequestParam(required = false) String nombre,
                                             @RequestParam(required = false) Especie especie,
                                             @RequestParam(required = false) String raza,
                                             @RequestParam(required = false) Sexo sexo,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaNacimiento,
                                             @RequestParam(required = false) BigDecimal pesoKg,
                                             HttpSession session,
                                             RedirectAttributes redirectAttributes) {
        String destino = "redirect:/propietario/mascotas";
        String error = validarMascota(nombre, especie, raza, sexo, fechaNacimiento, pesoKg);
        if (error != null) {
            return rechazar(redirectAttributes, destino, error, nombre, especie, raza, sexo, fechaNacimiento, pesoKg, null);
        }

        // El propietario siempre es el usuario de la sesión: no se puede registrar a nombre de otro
        Long idPropietario = (Long) session.getAttribute("idUsuario");
        Optional<Usuario> propietario = usuarioRepository.findById(idPropietario);
        if (propietario.isEmpty()) {
            session.invalidate();
            return "redirect:/login";
        }

        Mascota mascota = construirMascota(nombre, especie, raza, sexo, fechaNacimiento, pesoKg, propietario.get());
        mascotaRepository.save(mascota);

        redirectAttributes.addFlashAttribute("exito", "Mascota registrada con código " + mascota.getCodigoMascota());
        return destino;
    }

    // Vista para RECEPCIONISTA
    @GetMapping("/recepcion/mascotas")
    public String mascotasRecepcion(Model model) {
        model.addAttribute("mascotas", mascotaRepository.findAllByOrderByIdMascotaDesc());
        model.addAttribute("propietarios", usuarioRepository.findActivosByRol("PROPIETARIO"));
        cargarCatalogos(model);
        return "recepcion/mascotas";
    }

    @PostMapping("/recepcion/mascotas")
    @Transactional
    public String registrarMascotaRecepcion(@RequestParam(required = false) Long idPropietario,
                                           @RequestParam(required = false) String nombre,
                                           @RequestParam(required = false) Especie especie,
                                           @RequestParam(required = false) String raza,
                                           @RequestParam(required = false) Sexo sexo,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaNacimiento,
                                           @RequestParam(required = false) BigDecimal pesoKg,
                                           RedirectAttributes redirectAttributes) {
        String destino = "redirect:/recepcion/mascotas";

        if (idPropietario == null) {
            return rechazar(redirectAttributes, destino, "Seleccione el propietario de la mascota.",
                    nombre, especie, raza, sexo, fechaNacimiento, pesoKg, null);
        }
        String error = validarMascota(nombre, especie, raza, sexo, fechaNacimiento, pesoKg);
        if (error != null) {
            return rechazar(redirectAttributes, destino, error, nombre, especie, raza, sexo, fechaNacimiento, pesoKg, idPropietario);
        }

        // El propietario debe existir, tener el rol PROPIETARIO y estar activo
        Optional<Usuario> opt = usuarioRepository.findById(idPropietario);
        if (opt.isEmpty() || !"PROPIETARIO".equals(opt.get().getRol().getNombreRol()) || !opt.get().isActivo()) {
            return rechazar(redirectAttributes, destino, "El propietario seleccionado no existe o está inactivo.",
                    nombre, especie, raza, sexo, fechaNacimiento, pesoKg, null);
        }
        Usuario propietario = opt.get();

        Mascota mascota = construirMascota(nombre, especie, raza, sexo, fechaNacimiento, pesoKg, propietario);
        mascotaRepository.save(mascota);

        redirectAttributes.addFlashAttribute("exito", "Mascota registrada con código " + mascota.getCodigoMascota()
                + " a nombre de " + propietario.getNombreCompleto());
        return destino;
    }

    /** Reglas del SDD-10 y de formato. Devuelve null si todo está bien. */
    private String validarMascota(String nombre, Especie especie, String raza, Sexo sexo,
                                  LocalDate fechaNacimiento, BigDecimal pesoKg) {
        String nombreLimpio = Validaciones.normalizarEspacios(nombre);
        if (nombreLimpio.isEmpty() || especie == null || sexo == null) {
            return "Nombre, especie y sexo son obligatorios.";
        }
        if (!Validaciones.cumple(Validaciones.NOMBRE_MASCOTA, nombreLimpio)) {
            return "El nombre de la mascota debe tener entre 2 y 40 caracteres (letras, números y espacios).";
        }
        if (Validaciones.normalizarEspacios(raza).length() > 40) {
            return "La raza admite máximo 40 caracteres.";
        }
        // SDD-10: peso mayor que cero (mensaje exacto del SDD)
        if (pesoKg == null || pesoKg.compareTo(BigDecimal.ZERO) <= 0) {
            return "El peso debe ser mayor que cero";
        }
        if (pesoKg.compareTo(PESO_MAXIMO) > 0) {
            return "El peso no puede superar " + PESO_MAXIMO + " kg.";
        }
        if (pesoKg.scale() > 2) {
            return "El peso admite máximo 2 decimales (ejemplo: 12.50).";
        }
        if (fechaNacimiento != null) {
            LocalDate hoy = LocalDate.now();
            if (fechaNacimiento.isAfter(hoy)) {
                return "La fecha de nacimiento no puede ser una fecha futura.";
            }
            if (fechaNacimiento.isBefore(hoy.minusYears(EDAD_MAXIMA_ANIOS))) {
                return "La fecha de nacimiento no es válida (más de " + EDAD_MAXIMA_ANIOS + " años).";
            }
        }
        return null;
    }

    private void cargarCatalogos(Model model) {
        model.addAttribute("especies", Especie.values());
        model.addAttribute("sexos", Sexo.values());
        model.addAttribute("hoy", LocalDate.now());
    }

    /** Devuelve al formulario con el error y lo que el usuario ya había escrito. */
    private String rechazar(RedirectAttributes ra, String destino, String mensaje, String nombre, Especie especie,
                            String raza, Sexo sexo, LocalDate fechaNacimiento, BigDecimal pesoKg, Long idPropietario) {
        Mascota form = new Mascota();
        form.setNombre(Validaciones.normalizarEspacios(nombre));
        form.setEspecie(especie);
        form.setRaza(Validaciones.normalizarEspacios(raza));
        form.setSexo(sexo);
        form.setFechaNacimiento(fechaNacimiento);
        form.setPesoKg(pesoKg);
        ra.addFlashAttribute("error", mensaje);
        ra.addFlashAttribute("mascotaForm", form);
        ra.addFlashAttribute("idPropietarioSel", idPropietario);
        return destino;
    }

    private Mascota construirMascota(String nombre, Especie especie, String raza, Sexo sexo,
                                     LocalDate fechaNacimiento, BigDecimal pesoKg, Usuario propietario) {
        Mascota m = new Mascota();
        m.setCodigoMascota(siguienteCodigo());
        m.setNombre(Validaciones.normalizarEspacios(nombre));
        m.setEspecie(especie);
        m.setRaza(Validaciones.normalizarEspacios(raza));
        m.setSexo(sexo);
        m.setFechaNacimiento(fechaNacimiento);
        m.setPesoKg(pesoKg);
        m.setActivo(true);
        m.setPropietario(propietario);
        return m;
    }

    /** Genera MAS-0001, MAS-0002... saltando los códigos que ya existan (evita código duplicado). */
    private String siguienteCodigo() {
        long n = mascotaRepository.count() + 1;
        String codigo = String.format("MAS-%04d", n);
        while (mascotaRepository.existsByCodigoMascota(codigo)) {
            n++;
            codigo = String.format("MAS-%04d", n);
        }
        return codigo;
    }
}

package com.petsalud.controller;

import com.petsalud.model.Cita;
import com.petsalud.model.Consulta;
import com.petsalud.model.Mascota;
import com.petsalud.model.Usuario;
import com.petsalud.model.enums.EstadoCita;
import com.petsalud.model.enums.EstadoConsulta;
import com.petsalud.model.enums.TipoAtencion;
import com.petsalud.model.enums.TipoCita;
import com.petsalud.repository.CitaRepository;
import com.petsalud.repository.ConsultaRepository;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Flujo de citas y consultas:
 * - Propietario agenda cita (/propietario/citas)
 * - Recepción ve lista de citas y las pasa a veterinaria (/recepcion/citas)
 * - Veterinario ve las consultas pendientes (/veterinario/consultas)
 */
@Controller
public class CitaConsultaController {

    private final CitaRepository citaRepository;
    private final ConsultaRepository consultaRepository;
    private final MascotaRepository mascotaRepository;
    private final UsuarioRepository usuarioRepository;

    public CitaConsultaController(CitaRepository citaRepository,
                                  ConsultaRepository consultaRepository,
                                  MascotaRepository mascotaRepository,
                                  UsuarioRepository usuarioRepository) {
        this.citaRepository = citaRepository;
        this.consultaRepository = consultaRepository;
        this.mascotaRepository = mascotaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // ==================== PROPIETARIO: AGENDAR Y VER MIS CITAS ====================

    @GetMapping("/propietario/citas")
    public String citasPropietario(HttpSession session, Model model) {
        Long idPropietario = (Long) session.getAttribute("idUsuario");
        List<Mascota> misMascotas = mascotaRepository.findByPropietarioIdUsuarioOrderByIdMascotaDesc(idPropietario)
                .stream()
                .filter(Mascota::isActivo)
                .toList();

        model.addAttribute("mascotas", misMascotas);
        model.addAttribute("veterinarios", usuarioRepository.findActivosByRol("VETERINARIO"));
        model.addAttribute("tipos", TipoCita.values());
        model.addAttribute("citas", citaRepository.findByMascotaPropietarioIdUsuarioOrderByFechaHoraDesc(idPropietario));
        return "propietario/citas";
    }

    @PostMapping("/propietario/citas")
    @Transactional
    public String agendarCitaPropietario(@RequestParam(required = false) Long idMascota,
                                         @RequestParam(required = false) Long idVeterinario,
                                         @RequestParam(required = false) TipoCita tipo,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaHora,
                                         @RequestParam(required = false) String motivo,
                                         HttpSession session,
                                         RedirectAttributes redirectAttributes) {
        String destino = "redirect:/propietario/citas";
        Long idPropietario = (Long) session.getAttribute("idUsuario");
        String motivoLimpio = Validaciones.normalizarEspacios(motivo);

        String error = validarDatosCita(idMascota, idVeterinario, tipo, fechaHora, motivoLimpio);
        if (error != null) {
            return rechazarCita(redirectAttributes, destino, error, idMascota, idVeterinario, tipo, fechaHora, motivoLimpio);
        }

        Optional<Mascota> optMascota = mascotaRepository.findById(idMascota);
        if (optMascota.isEmpty() || !optMascota.get().isActivo()
                || !optMascota.get().getPropietario().getIdUsuario().equals(idPropietario)) {
            return rechazarCita(redirectAttributes, destino, "La mascota seleccionada no es válida.",
                    null, idVeterinario, tipo, fechaHora, motivoLimpio);
        }

        Optional<Usuario> optVet = usuarioRepository.findById(idVeterinario);
        if (optVet.isEmpty() || !"VETERINARIO".equals(optVet.get().getRol().getNombreRol()) || !optVet.get().isActivo()) {
            return rechazarCita(redirectAttributes, destino, "El veterinario seleccionado no está disponible.",
                    idMascota, null, tipo, fechaHora, motivoLimpio);
        }

        Cita cita = new Cita();
        cita.setCodigoCita(siguienteCodigoCita());
        cita.setMascota(optMascota.get());
        cita.setVeterinario(optVet.get());
        cita.setTipo(tipo);
        cita.setFechaHora(fechaHora);
        cita.setMotivo(motivoLimpio);
        cita.setEstado(EstadoCita.PENDIENTE);
        citaRepository.save(cita);

        redirectAttributes.addFlashAttribute("exito",
                "Cita " + cita.getCodigoCita() + " agendada para " + optMascota.get().getNombre() + ".");
        return destino;
    }

    @PostMapping("/propietario/citas/{id}/cancelar")
    @Transactional
    public String cancelarCitaPropietario(@PathVariable Long id,
                                          HttpSession session,
                                          RedirectAttributes redirectAttributes) {
        Long idPropietario = (Long) session.getAttribute("idUsuario");
        Optional<Cita> opt = citaRepository.findById(id);
        if (opt.isEmpty() || !opt.get().getMascota().getPropietario().getIdUsuario().equals(idPropietario)) {
            redirectAttributes.addFlashAttribute("error", "Cita no encontrada.");
            return "redirect:/propietario/citas";
        }
        Cita cita = opt.get();
        if (cita.getEstado() != EstadoCita.PENDIENTE) {
            redirectAttributes.addFlashAttribute("error", "Solo se pueden cancelar citas pendientes.");
            return "redirect:/propietario/citas";
        }
        cita.setEstado(EstadoCita.CANCELADA);
        cita.setMotivoCancelacion("Cancelada por el propietario");
        citaRepository.save(cita);

        redirectAttributes.addFlashAttribute("exito", "Cita " + cita.getCodigoCita() + " cancelada.");
        return "redirect:/propietario/citas";
    }

    // ==================== RECEPCIÓN: LISTA DE CITAS Y PASAR A VETERINARIA ====================

    @GetMapping("/recepcion/citas")
    public String citasRecepcion(Model model) {
        List<Mascota> mascotasActivas = mascotaRepository.findAllByOrderByIdMascotaDesc()
                .stream()
                .filter(Mascota::isActivo)
                .toList();

        model.addAttribute("citas", citaRepository.findAllByOrderByFechaHoraDesc());
        model.addAttribute("mascotas", mascotasActivas);
        model.addAttribute("veterinarios", usuarioRepository.findActivosByRol("VETERINARIO"));
        model.addAttribute("tipos", TipoCita.values());
        return "recepcion/citas";
    }

    @PostMapping("/recepcion/citas")
    @Transactional
    public String agendarCitaRecepcion(@RequestParam(required = false) Long idMascota,
                                       @RequestParam(required = false) Long idVeterinario,
                                       @RequestParam(required = false) TipoCita tipo,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaHora,
                                       @RequestParam(required = false) String motivo,
                                       RedirectAttributes redirectAttributes) {
        String destino = "redirect:/recepcion/citas";
        String motivoLimpio = Validaciones.normalizarEspacios(motivo);

        String error = validarDatosCita(idMascota, idVeterinario, tipo, fechaHora, motivoLimpio);
        if (error != null) {
            return rechazarCita(redirectAttributes, destino, error, idMascota, idVeterinario, tipo, fechaHora, motivoLimpio);
        }

        Optional<Mascota> optMascota = mascotaRepository.findById(idMascota);
        if (optMascota.isEmpty() || !optMascota.get().isActivo()) {
            return rechazarCita(redirectAttributes, destino, "La mascota seleccionada no es válida o está inactiva.",
                    null, idVeterinario, tipo, fechaHora, motivoLimpio);
        }

        Optional<Usuario> optVet = usuarioRepository.findById(idVeterinario);
        if (optVet.isEmpty() || !"VETERINARIO".equals(optVet.get().getRol().getNombreRol()) || !optVet.get().isActivo()) {
            return rechazarCita(redirectAttributes, destino, "El veterinario seleccionado no está disponible.",
                    idMascota, null, tipo, fechaHora, motivoLimpio);
        }

        Cita cita = new Cita();
        cita.setCodigoCita(siguienteCodigoCita());
        cita.setMascota(optMascota.get());
        cita.setVeterinario(optVet.get());
        cita.setTipo(tipo);
        cita.setFechaHora(fechaHora);
        cita.setMotivo(motivoLimpio);
        cita.setEstado(EstadoCita.PENDIENTE);
        citaRepository.save(cita);

        redirectAttributes.addFlashAttribute("exito",
                "Cita " + cita.getCodigoCita() + " registrada para " + optMascota.get().getNombre() + ".");
        return destino;
    }

    @PostMapping("/recepcion/citas/{id}/pasar")
    @Transactional
    public String pasarCitaAVeterinaria(@PathVariable Long id,
                                        HttpSession session,
                                        RedirectAttributes redirectAttributes) {
        Optional<Cita> optCita = citaRepository.findById(id);
        if (optCita.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Cita no encontrada.");
            return "redirect:/recepcion/citas";
        }
        Cita cita = optCita.get();
        if (cita.getEstado() != EstadoCita.PENDIENTE || consultaRepository.existsByCitaIdCita(id)) {
            redirectAttributes.addFlashAttribute("error", "Esta cita ya fue pasada a veterinaria o no está pendiente.");
            return "redirect:/recepcion/citas";
        }

        Long idRecepcionista = (Long) session.getAttribute("idUsuario");
        Optional<Usuario> optRecepcionista = usuarioRepository.findById(idRecepcionista);
        if (optRecepcionista.isEmpty()) {
            session.invalidate();
            return "redirect:/login";
        }

        Consulta consulta = new Consulta();
        consulta.setCodigoConsulta(siguienteCodigoConsulta());
        consulta.setTipoAtencion(TipoAtencion.valueOf(cita.getTipo().name()));
        consulta.setFechaHoraLlegada(LocalDateTime.now());
        consulta.setPesoKg(cita.getMascota().getPesoKg());
        consulta.setAnamnesis(cita.getMotivo());
        consulta.setEstado(EstadoConsulta.EN_ATENCION);
        consulta.setValorConsulta(BigDecimal.ZERO);
        consulta.setTotal(BigDecimal.ZERO);
        consulta.setMascota(cita.getMascota());
        consulta.setVeterinario(cita.getVeterinario());
        consulta.setRecepcionista(optRecepcionista.get());
        consulta.setCita(cita);

        cita.setEstado(EstadoCita.CONFIRMADA);
        citaRepository.save(cita);
        consultaRepository.save(consulta);

        redirectAttributes.addFlashAttribute("exito",
                "Cita " + cita.getCodigoCita() + " pasada a " + cita.getVeterinario().getNombreCompleto()
                        + " (Consulta " + consulta.getCodigoConsulta() + ").");
        return "redirect:/recepcion/citas";
    }

    @PostMapping("/recepcion/citas/{id}/cancelar")
    @Transactional
    public String cancelarCitaRecepcion(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Optional<Cita> opt = citaRepository.findById(id);
        if (opt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Cita no encontrada.");
            return "redirect:/recepcion/citas";
        }
        Cita cita = opt.get();
        if (cita.getEstado() != EstadoCita.PENDIENTE) {
            redirectAttributes.addFlashAttribute("error", "Solo se pueden cancelar citas pendientes.");
            return "redirect:/recepcion/citas";
        }
        cita.setEstado(EstadoCita.CANCELADA);
        cita.setMotivoCancelacion("Cancelada por recepción");
        citaRepository.save(cita);

        redirectAttributes.addFlashAttribute("exito", "Cita " + cita.getCodigoCita() + " cancelada.");
        return "redirect:/recepcion/citas";
    }

    // ==================== VETERINARIO: VER CONSULTAS PENDIENTES ====================

    @GetMapping("/veterinario/consultas")
    public String consultasVeterinario(HttpSession session, Model model) {
        Long idVeterinario = (Long) session.getAttribute("idUsuario");
        List<Consulta> pendientes = consultaRepository
                .findByVeterinarioIdUsuarioAndEstadoOrderByFechaHoraLlegadaAsc(idVeterinario, EstadoConsulta.EN_ATENCION);
        List<Cita> citasProgramadas = citaRepository
                .findByVeterinarioIdUsuarioAndEstadoOrderByFechaHoraAsc(idVeterinario, EstadoCita.PENDIENTE);
        List<Consulta> atendidas = consultaRepository
                .findByVeterinarioIdUsuarioOrderByFechaHoraLlegadaDesc(idVeterinario)
                .stream()
                .filter(c -> c.getEstado() != EstadoConsulta.EN_ATENCION)
                .toList();

        model.addAttribute("consultasPendientes", pendientes);
        model.addAttribute("citasProgramadas", citasProgramadas);
        model.addAttribute("consultasAtendidas", atendidas);
        return "veterinario/consultas";
    }

    @PostMapping("/veterinario/consultas/{id}/atender")
    @Transactional
    public String marcarConsultaAtendida(@PathVariable Long id,
                                         @RequestParam(required = false) String diagnostico,
                                         @RequestParam(required = false) String tratamiento,
                                         HttpSession session,
                                         RedirectAttributes redirectAttributes) {
        Long idVeterinario = (Long) session.getAttribute("idUsuario");
        Optional<Consulta> opt = consultaRepository.findById(id);
        if (opt.isEmpty() || !opt.get().getVeterinario().getIdUsuario().equals(idVeterinario)) {
            redirectAttributes.addFlashAttribute("error", "Consulta no encontrada.");
            return "redirect:/veterinario/consultas";
        }
        Consulta consulta = opt.get();
        if (consulta.getEstado() != EstadoConsulta.EN_ATENCION) {
            redirectAttributes.addFlashAttribute("error", "Esta consulta ya fue atendida.");
            return "redirect:/veterinario/consultas";
        }

        String diagLimpio = Validaciones.normalizarEspacios(diagnostico);
        String tratLimpio = Validaciones.normalizarEspacios(tratamiento);
        if (!diagLimpio.isEmpty()) {
            consulta.setDiagnostico(diagLimpio);
        }
        if (!tratLimpio.isEmpty()) {
            consulta.setTratamiento(tratLimpio);
        }
        consulta.setEstado(EstadoConsulta.PENDIENTE_PAGO);

        if (consulta.getCita() != null) {
            consulta.getCita().setEstado(EstadoCita.ATENDIDA);
            citaRepository.save(consulta.getCita());
        }
        consultaRepository.save(consulta);

        redirectAttributes.addFlashAttribute("exito",
                "Consulta " + consulta.getCodigoConsulta() + " marcada como atendida.");
        return "redirect:/veterinario/consultas";
    }

    // ==================== VALIDACIONES Y CÓDIGOS ====================

    private String validarDatosCita(Long idMascota, Long idVeterinario, TipoCita tipo,
                                    LocalDateTime fechaHora, String motivo) {
        if (idMascota == null || idVeterinario == null || tipo == null || fechaHora == null) {
            return "Mascota, veterinario, tipo de cita y fecha/hora son obligatorios.";
        }
        if (fechaHora.isBefore(LocalDateTime.now().minusMinutes(5))) {
            return "La fecha y hora de la cita no puede estar en el pasado.";
        }
        if (motivo.length() < 3 || motivo.length() > 255) {
            return "Describe el motivo de la cita (entre 3 y 255 caracteres).";
        }
        return null;
    }

    private String rechazarCita(RedirectAttributes ra, String destino, String mensaje,
                                Long idMascota, Long idVeterinario, TipoCita tipo,
                                LocalDateTime fechaHora, String motivo) {
        ra.addFlashAttribute("error", mensaje);
        ra.addFlashAttribute("idMascotaSel", idMascota);
        ra.addFlashAttribute("idVeterinarioSel", idVeterinario);
        ra.addFlashAttribute("tipoSel", tipo);
        ra.addFlashAttribute("fechaHoraSel", fechaHora);
        ra.addFlashAttribute("motivoSel", motivo);
        return destino;
    }

    private String siguienteCodigoCita() {
        long n = citaRepository.count() + 1;
        String codigo = String.format("CIT-%04d", n);
        while (citaRepository.existsByCodigoCita(codigo)) {
            n++;
            codigo = String.format("CIT-%04d", n);
        }
        return codigo;
    }

    private String siguienteCodigoConsulta() {
        long n = consultaRepository.count() + 1;
        String codigo = String.format("CON-%04d", n);
        while (consultaRepository.existsByCodigoConsulta(codigo)) {
            n++;
            codigo = String.format("CON-%04d", n);
        }
        return codigo;
    }
}

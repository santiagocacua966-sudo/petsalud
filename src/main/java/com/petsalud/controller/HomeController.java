package com.petsalud.controller;

import com.petsalud.repository.MascotaRepository;
import com.petsalud.repository.MedicamentoRepository;
import com.petsalud.repository.UsuarioRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;

@Controller
public class HomeController {

    private final UsuarioRepository usuarioRepository;
    private final MascotaRepository mascotaRepository;
    private final MedicamentoRepository medicamentoRepository;

    public HomeController(UsuarioRepository usuarioRepository,
                          MascotaRepository mascotaRepository,
                          MedicamentoRepository medicamentoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.mascotaRepository = mascotaRepository;
        this.medicamentoRepository = medicamentoRepository;
    }

    /** Página de aterrizaje pública (no requiere sesión). */
    @GetMapping("/")
    public String aterrizaje(HttpSession session, Model model) {
        model.addAttribute("conSesion", session.getAttribute("idUsuario") != null);
        model.addAttribute("totalMascotas", mascotaRepository.count());
        model.addAttribute("totalVeterinarios", usuarioRepository.findActivosByRol("VETERINARIO").size());
        model.addAttribute("totalMedicamentos", medicamentoRepository.count());
        return "bienvenida";
    }

    @GetMapping("/inicio")
    public String inicio(HttpSession session, Model model) {
        Long idUsuario = (Long) session.getAttribute("idUsuario");
        String rol = (String) session.getAttribute("rol");

        model.addAttribute("totalUsuarios", usuarioRepository.count());
        model.addAttribute("totalMascotas", mascotaRepository.count());
        model.addAttribute("totalMedicamentos", medicamentoRepository.count());
        model.addAttribute("totalAlertas", medicamentoRepository.findAlertasInventario(LocalDate.now().plusDays(30)).size());

        if ("PROPIETARIO".equals(rol)) {
            model.addAttribute("misMascotasCount", mascotaRepository.findByPropietarioIdUsuarioOrderByIdMascotaDesc(idUsuario).size());
        }
        return "inicio";
    }

    @GetMapping("/acceso-denegado")
    public String accesoDenegado() {
        return "acceso-denegado";
    }
}

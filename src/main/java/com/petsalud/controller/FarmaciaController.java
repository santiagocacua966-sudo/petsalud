package com.petsalud.controller;

import com.petsalud.model.Medicamento;
import com.petsalud.model.enums.TipoMedicamento;
import com.petsalud.repository.MedicamentoRepository;
import com.petsalud.util.Validaciones;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * SDD-08 y SDD-09: CRUD de medicamentos, vacunas e insumos, y alertas de stock mínimo y vencimiento.
 */
@Controller
@RequestMapping("/farmacia")
public class FarmaciaController {

    /** Límites razonables (DECIMAL(12,2) y columnas INT del schema). */
    private static final BigDecimal PRECIO_MAXIMO = new BigDecimal("9999999999.99");
    private static final int STOCK_MAXIMO = 1_000_000;

    private final MedicamentoRepository medicamentoRepository;

    public FarmaciaController(MedicamentoRepository medicamentoRepository) {
        this.medicamentoRepository = medicamentoRepository;
    }

    @GetMapping("/medicamentos")
    public String listarMedicamentos(Model model) {
        cargarListas(model);
        if (!model.containsAttribute("medicamentoForm")) {
            model.addAttribute("medicamentoForm", new Medicamento());
        }
        return "farmacia/medicamentos";
    }

    @GetMapping("/medicamentos/editar/{id}")
    public String cargarEdicion(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Medicamento> opt = medicamentoRepository.findById(id);
        if (opt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Ítem de farmacia no encontrado.");
            return "redirect:/farmacia/medicamentos";
        }
        if (!model.containsAttribute("medicamentoForm")) {
            model.addAttribute("medicamentoForm", opt.get());
        }
        cargarListas(model);
        return "farmacia/medicamentos";
    }

    @PostMapping("/medicamentos/guardar")
    @Transactional
    public String guardarMedicamento(@RequestParam(required = false) Long idMedicamento,
                                     @RequestParam(required = false) String nombre,
                                     @RequestParam(required = false) String presentacion,
                                     @RequestParam(required = false) TipoMedicamento tipo,
                                     @RequestParam(required = false) Integer stockActual,
                                     @RequestParam(required = false) Integer stockMinimo,
                                     @RequestParam(required = false) BigDecimal precioUnitario,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaVencimiento,
                                     @RequestParam(defaultValue = "false") boolean activo,
                                     RedirectAttributes redirectAttributes) {
        String nombreLimpio = Validaciones.normalizarEspacios(nombre);
        String presentacionLimpia = Validaciones.normalizarEspacios(presentacion);

        Medicamento form = new Medicamento();
        form.setIdMedicamento(idMedicamento);
        form.setNombre(nombreLimpio);
        form.setPresentacion(presentacionLimpia);
        form.setTipo(tipo);
        form.setStockActual(stockActual);
        form.setStockMinimo(stockMinimo);
        form.setPrecioUnitario(precioUnitario);
        form.setFechaVencimiento(fechaVencimiento);
        form.setActivo(activo);

        // Campos obligatorios
        if (nombreLimpio.isEmpty() || tipo == null || stockActual == null || stockMinimo == null
                || precioUnitario == null || fechaVencimiento == null) {
            return rechazar(redirectAttributes, form, "Nombre, tipo, stock actual, stock mínimo, precio y fecha de vencimiento son obligatorios.");
        }
        if (nombreLimpio.length() < 2 || nombreLimpio.length() > 80) {
            return rechazar(redirectAttributes, form, "El nombre debe tener entre 2 y 80 caracteres.");
        }
        if (presentacionLimpia.length() > 60) {
            return rechazar(redirectAttributes, form, "La presentación admite máximo 60 caracteres.");
        }
        // SDD-08: Stock y precio no negativos
        if (stockActual < 0 || stockMinimo < 0 || precioUnitario.compareTo(BigDecimal.ZERO) < 0) {
            return rechazar(redirectAttributes, form, "Stock y precio deben ser mayores o iguales a cero.");
        }
        if (stockActual > STOCK_MAXIMO || stockMinimo > STOCK_MAXIMO) {
            return rechazar(redirectAttributes, form, "El stock no puede superar " + STOCK_MAXIMO + " unidades.");
        }
        if (precioUnitario.compareTo(PRECIO_MAXIMO) > 0 || precioUnitario.scale() > 2) {
            return rechazar(redirectAttributes, form, "El precio debe tener máximo 2 decimales y no superar 9.999.999.999,99.");
        }
        Medicamento med;
        if (idMedicamento == null) {
            // No se registra un ítem nuevo que ya llega vencido
            if (fechaVencimiento.isBefore(LocalDate.now())) {
                return rechazar(redirectAttributes, form, "No se puede registrar un ítem nuevo con la fecha de vencimiento ya pasada.");
            }
            med = new Medicamento();
            med.setCodigoSku(siguienteSku());
        } else {
            Optional<Medicamento> opt = medicamentoRepository.findById(idMedicamento);
            if (opt.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Ítem de farmacia no encontrado.");
                return "redirect:/farmacia/medicamentos";
            }
            med = opt.get();
        }

        med.setNombre(nombreLimpio);
        med.setPresentacion(presentacionLimpia);
        med.setTipo(tipo);
        med.setStockActual(stockActual);
        med.setStockMinimo(stockMinimo);
        med.setPrecioUnitario(precioUnitario);
        med.setFechaVencimiento(fechaVencimiento);
        med.setActivo(activo);

        medicamentoRepository.save(med);

        String mensaje = "Ítem de farmacia " + med.getCodigoSku() + " guardado correctamente.";
        if (med.isActivo() && med.isBajoMinimo()) {
            mensaje += " Atención: quedó por debajo del stock mínimo y aparecerá en Alertas.";
        } else if (med.isActivo() && med.isProximoAVencer()) {
            mensaje += " Atención: vence en los próximos 30 días y aparecerá en Alertas.";
        }
        redirectAttributes.addFlashAttribute("exito", mensaje);
        return "redirect:/farmacia/medicamentos";
    }

    @PostMapping("/medicamentos/estado/{id}")
    @Transactional
    public String cambiarEstado(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Optional<Medicamento> opt = medicamentoRepository.findById(id);
        if (opt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Ítem de farmacia no encontrado.");
            return "redirect:/farmacia/medicamentos";
        }
        Medicamento med = opt.get();
        med.setActivo(!med.isActivo());
        medicamentoRepository.save(med);
        redirectAttributes.addFlashAttribute("exito",
                "Ítem " + med.getCodigoSku() + " actualizado a " + (med.isActivo() ? "ACTIVO" : "INACTIVO") + ".");
        return "redirect:/farmacia/medicamentos";
    }

    // SDD-09: Alertas de stock mínimo y vencimiento en los próximos 30 días
    @GetMapping("/alertas")
    public String verAlertas(Model model) {
        LocalDate fechaLimite = LocalDate.now().plusDays(30);
        List<Medicamento> alertas = medicamentoRepository.findAlertasInventario(fechaLimite);
        model.addAttribute("alertas", alertas);
        model.addAttribute("fechaLimite", fechaLimite);
        model.addAttribute("totalBajoMinimo", alertas.stream().filter(Medicamento::isBajoMinimo).count());
        model.addAttribute("totalVencidos", alertas.stream().filter(Medicamento::isVencido).count());
        model.addAttribute("totalPorVencer", alertas.stream().filter(m -> m.isProximoAVencer() && !m.isVencido()).count());
        return "farmacia/alertas";
    }

    private void cargarListas(Model model) {
        model.addAttribute("medicamentos", medicamentoRepository.findAllByOrderByIdMedicamentoAsc());
        model.addAttribute("tipos", TipoMedicamento.values());
    }

    /** Genera MED-0001, MED-0002... saltando los códigos que ya existan (evita SKU duplicado). */
    private String siguienteSku() {
        long n = medicamentoRepository.count() + 1;
        String sku = String.format("MED-%04d", n);
        while (medicamentoRepository.existsByCodigoSku(sku)) {
            n++;
            sku = String.format("MED-%04d", n);
        }
        return sku;
    }

    private String rechazar(RedirectAttributes redirectAttributes, Medicamento form, String mensaje) {
        redirectAttributes.addFlashAttribute("error", mensaje);
        redirectAttributes.addFlashAttribute("medicamentoForm", form);
        return form.getIdMedicamento() == null
                ? "redirect:/farmacia/medicamentos"
                : "redirect:/farmacia/medicamentos/editar/" + form.getIdMedicamento();
    }
}

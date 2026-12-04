package com.petsalud.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.net.URI;

/**
 * Evita la página blanca de error ("Whitelabel Error Page") cuando un formulario llega
 * con un dato mal escrito (ej. letras en el peso o una fecha inválida) o falta un campo.
 * Devuelve al usuario a la misma página con un mensaje claro (patrón PRG).
 */
@ControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public String datoInvalido(Exception ex, HttpServletRequest request) {
        String campo = "";
        if (ex instanceof MethodArgumentTypeMismatchException m) {
            campo = m.getName();
        } else if (ex instanceof MissingServletRequestParameterException m) {
            campo = m.getParameterName();
        }
        String mensaje = campo.isEmpty()
                ? "Revisa el formulario: hay un dato con formato inválido."
                : "Revisa el campo «" + nombreLegible(campo) + "»: está vacío o tiene un formato inválido.";
        return volver(request, mensaje);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public String datoDuplicado(HttpServletRequest request) {
        return volver(request, "No se pudo guardar: algún dato ya existe o no cumple las reglas de la base de datos.");
    }

    private String volver(HttpServletRequest request, String mensaje) {
        RequestContextUtils.getOutputFlashMap(request).put("error", mensaje);
        return "redirect:" + rutaAnterior(request);
    }

    /** Toma solo la ruta de la página anterior (nunca otro dominio) para volver a ella. */
    private String rutaAnterior(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        String contexto = request.getContextPath();
        if (referer != null) {
            try {
                String ruta = URI.create(referer).getPath();
                if (ruta != null && ruta.startsWith(contexto)) {
                    ruta = ruta.substring(contexto.length());
                    if (ruta.startsWith("/") && !ruta.startsWith("//")) {
                        return ruta;
                    }
                }
            } catch (IllegalArgumentException ignorada) {
                // Referer mal formado: se usa la ruta por defecto
            }
        }
        return "/inicio";
    }

    private String nombreLegible(String campo) {
        return switch (campo) {
            case "pesoKg" -> "Peso (kg)";
            case "fechaNacimiento" -> "Fecha de nacimiento";
            case "fechaVencimiento" -> "Fecha de vencimiento";
            case "stockActual" -> "Stock actual";
            case "stockMinimo" -> "Stock mínimo";
            case "precioUnitario" -> "Precio unitario";
            case "idPropietario" -> "Propietario";
            case "idRol" -> "Rol";
            case "especie" -> "Especie";
            case "sexo" -> "Sexo";
            case "tipo" -> "Tipo";
            default -> campo;
        };
    }
}

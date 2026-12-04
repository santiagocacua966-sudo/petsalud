package com.petsalud.config;

import com.petsalud.security.Permisos;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Datos que todas las plantillas Thymeleaf necesitan (reemplaza el c:set que hacía menu.jspf).
 * Es un @ControllerAdvice de Spring MVC: no es una capa @Service, así que respeta la Puerta 0.
 */
@ControllerAdvice
public class PlantillaAdvice {

    /** Nombre amigable del rol en sesión. No crea una sesión nueva si el visitante no ha iniciado. */
    @ModelAttribute("rolNombre")
    public String rolNombre(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return "";
        }
        Object rol = session.getAttribute("rol");
        return rol instanceof String r ? Permisos.nombreRol(r) : "";
    }
}

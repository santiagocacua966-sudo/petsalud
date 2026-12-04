package com.petsalud.security;

import com.petsalud.model.Usuario;
import com.petsalud.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Optional;

/**
 * Interceptor MVC para validación de sesión activa, bloqueo de cuentas inactivas (SDD-05)
 * y autorización por rol según matriz de permisos (SDD-06).
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final UsuarioRepository usuarioRepository;

    public AuthInterceptor(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String contextPath = request.getContextPath();
        String uri = request.getRequestURI().substring(contextPath.length());

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("idUsuario") == null || session.getAttribute("rol") == null) {
            response.sendRedirect(contextPath + "/login");
            return false;
        }

        // SDD-05: Si el Administrador inactivó la cuenta mientras tenía sesión abierta, invalidar en la siguiente petición
        Long idUsuario = (Long) session.getAttribute("idUsuario");
        Optional<Usuario> optUsuario = usuarioRepository.findById(idUsuario);
        if (optUsuario.isEmpty() || !optUsuario.get().isActivo()) {
            session.invalidate();
            response.sendRedirect(contextPath + "/login?inactivo=true");
            return false;
        }

        // Sincronizar rol actual en sesión por si fue actualizado
        String rolActual = optUsuario.get().getRol().getNombreRol();
        session.setAttribute("rol", rolActual);
        session.setAttribute("nombreUsuario", optUsuario.get().getNombreCompleto());

        // SDD-06: Verificar matriz de permisos por rol
        if (!Permisos.permite(rolActual, uri)) {
            response.sendRedirect(contextPath + "/acceso-denegado");
            return false;
        }

        return true;
    }
}

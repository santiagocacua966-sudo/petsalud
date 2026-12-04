package com.petsalud.security;

/**
 * Matriz de permisos por ruta MVC según la Tabla 7 de la Especificación SDD.
 * Regla Puerta 0: Sin Spring Security. Autorización por rol mediante HandlerInterceptor.
 */
public final class Permisos {

    private Permisos() {}

    /** Nombre amigable del rol para mostrarlo en las vistas (menú, perfil, acceso denegado). */
    public static String nombreRol(String rol) {
        if (rol == null) {
            return "";
        }
        return switch (rol) {
            case "ADMIN" -> "Administración";
            case "RECEPCIONISTA" -> "Recepción";
            case "VETERINARIO" -> "Veterinaria";
            case "AUXILIAR_FARMACIA" -> "Farmacia";
            case "PROPIETARIO" -> "Propietario";
            default -> rol;
        };
    }

    public static boolean permite(String rol, String uri) {
        if (rol == null || uri == null) {
            return false;
        }

        // Rutas comunes para cualquier usuario autenticado
        if (uri.equals("/") || uri.equals("/inicio") || uri.equals("/acceso-denegado")
                || uri.equals("/perfil") || uri.equals("/perfil/clave") || uri.equals("/logout")) {
            return true;
        }

        // Rutas de Administrador
        if (uri.startsWith("/admin/usuarios") || uri.startsWith("/admin/dashboard")) {
            return "ADMIN".equals(rol);
        }

        // Rutas de Farmacia (Inventario y Alertas: ADMIN y AUXILIAR_FARMACIA)
        if (uri.startsWith("/farmacia/medicamentos") || uri.startsWith("/farmacia/alertas")
                || uri.equals("/reportes/inventario/excel")) {
            return "ADMIN".equals(rol) || "AUXILIAR_FARMACIA".equals(rol);
        }

        // Entregas de farmacia (Sprint 2: solo AUXILIAR_FARMACIA)
        if (uri.startsWith("/farmacia/entregas")) {
            return "AUXILIAR_FARMACIA".equals(rol);
        }

        // Portal del Propietario
        if (uri.startsWith("/propietario/mascotas") || uri.startsWith("/propietario/citas")) {
            return "PROPIETARIO".equals(rol);
        }

        // Rutas de Recepción
        if (uri.startsWith("/recepcion/citas") || uri.startsWith("/recepcion/mascotas")
                || uri.startsWith("/recepcion/llegadas") || uri.startsWith("/recepcion/caja")
                || uri.equals("/reportes/cierre-caja/pdf")) {
            return "RECEPCIONISTA".equals(rol);
        }

        // Reporte de atenciones Excel (ADMIN y RECEPCIONISTA)
        if (uri.equals("/reportes/atenciones/excel")) {
            return "ADMIN".equals(rol) || "RECEPCIONISTA".equals(rol);
        }

        // Rutas de Veterinario
        if (uri.startsWith("/veterinario/agenda") || uri.startsWith("/veterinario/consultas")) {
            return "VETERINARIO".equals(rol);
        }

        // Agenda diaria en Word (RECEPCIONISTA y VETERINARIO)
        if (uri.equals("/reportes/agenda/word")) {
            return "RECEPCIONISTA".equals(rol) || "VETERINARIO".equals(rol);
        }

        // Fórmulas PDF
        if (uri.startsWith("/consultas/") && uri.endsWith("/formula/pdf")) {
            return "ADMIN".equals(rol) || "VETERINARIO".equals(rol)
                    || "AUXILIAR_FARMACIA".equals(rol) || "PROPIETARIO".equals(rol);
        }

        // Ficha clínica, certificados Word y código QR de mascota
        if (uri.startsWith("/mascotas/") || uri.startsWith("/qr/")) {
            return "ADMIN".equals(rol) || "RECEPCIONISTA".equals(rol)
                    || "VETERINARIO".equals(rol) || "PROPIETARIO".equals(rol);
        }

        // Negar por defecto cualquier ruta no declarada
        return false;
    }
}

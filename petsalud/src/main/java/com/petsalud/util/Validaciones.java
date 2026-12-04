package com.petsalud.util;

import java.util.regex.Pattern;

/**
 * Reglas de validación compartidas por los controladores.
 * Es una clase de utilidades estáticas (no es una capa @Service), así que respeta la Puerta 0.
 * Los límites de longitud coinciden con las columnas de sql/schema.sql.
 */
public final class Validaciones {

    private Validaciones() {}

    /** SDD-01: mínimo 8 caracteres, al menos 1 mayúscula y 1 número (máx. 72 por el límite de BCrypt). */
    public static final Pattern CLAVE = Pattern.compile("^(?=.*[A-ZÁÉÍÓÚÑ])(?=.*\\d).{8,72}$");

    /** Documento de identidad: solo números, entre 6 y 15 dígitos. */
    public static final Pattern DOCUMENTO = Pattern.compile("^\\d{6,15}$");

    /** Teléfono opcional: solo números, entre 7 y 15 dígitos. */
    public static final Pattern TELEFONO = Pattern.compile("^\\d{7,15}$");

    /** Correo electrónico con formato usuario@dominio.ext. */
    public static final Pattern CORREO = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    /** Nombres de personas: letras (incluye tildes y ñ), espacios, punto, apóstrofe y guion. */
    public static final Pattern NOMBRE_PERSONA = Pattern.compile("^[\\p{L} .'-]{3,120}$");

    /** Nombre de mascota: letras, números y espacios (ej. "Toby", "Luna 2"). */
    public static final Pattern NOMBRE_MASCOTA = Pattern.compile("^[\\p{L}\\d .'-]{2,40}$");

    /** Tarjeta profesional veterinaria: letras, números y guion (ej. TP-12345). */
    public static final Pattern TARJETA = Pattern.compile("^[A-Za-z0-9-]{4,20}$");

    /** Devuelve el texto sin espacios a los lados; null se convierte en cadena vacía. */
    public static String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }

    /** Une espacios repetidos ("Ana   María" -> "Ana María"). */
    public static String normalizarEspacios(String valor) {
        return limpiar(valor).replaceAll("\\s+", " ");
    }

    public static boolean vacio(String valor) {
        return valor == null || valor.trim().isEmpty();
    }

    public static boolean cumple(Pattern patron, String valor) {
        return valor != null && patron.matcher(valor).matches();
    }

    /** Valida un teléfono opcional: vacío es válido; si se escribe, debe cumplir el formato. */
    public static boolean telefonoValido(String telefono) {
        return vacio(telefono) || cumple(TELEFONO, telefono.trim());
    }
}

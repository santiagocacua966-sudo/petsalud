# PetSalud · Sprint 1 (SDD-01 a SDD-10)

## Cumplimiento de la Constitución Arquitectónica (Puerta 0)
- **Java 21 + Spring Boot MVC**: `@Controller`, `@GetMapping`, `@PostMapping` y redirecciones PRG. Sin Servlets manuales (`HttpServlet` / `web.xml`).
- **Vistas Thymeleaf + fragmentos + Bootstrap 5**: Ubicadas en `src/main/resources/templates/` (fragmentos en `templates/fragments/`). Sin scriptlets ni lógica de negocio en la vista.
- **Sin capa `@Service`**: Los controladores inyectan directamente `UsuarioRepository`, `RolRepository`, `MascotaRepository` y `MedicamentoRepository`.
- **Sin Spring Security**: Autenticación con `HttpSession` + `jBCrypt`, autorización con `AuthInterceptor` (`HandlerInterceptor`) y `Permisos`.
- **Sin APIs REST**: Cero `@RestController` o endpoints JSON.
- **MySQL 8 en la nube (Railway o Aiven)**: Sin Clever Cloud, sin H2 y sin MongoDB.

## Usuarios de Prueba Cargados por `sql/data.sql`
| Rol | Correo | Contraseña | Estado |
|---|---|---|---|
| `ADMIN` | `admin@petsalud.com` | `PetSalud2026` | Activo |
| `RECEPCIONISTA` | `recepcion@petsalud.com` | `PetSalud2026` | Activo |
| `VETERINARIO` | `vet@petsalud.com` | `PetSalud2026` | Activo (TP-12345) |
| `AUXILIAR_FARMACIA` | `farmacia@petsalud.com` | `PetSalud2026` | Activo |
| `AUXILIAR_FARMACIA` | `paula.inactiva@petsalud.com` | `Paula2026` | Inactivo (Prueba SDD-05) |
| `PROPIETARIO` | `laura@mail.com` | `Laura2026` | Activo |

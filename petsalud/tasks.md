# Lista de Tareas Trazables — Sprint 1 (Puerta 3 SDD)
**Proyecto:** PetSalud · Clínica Veterinaria PetSalud S.A.S.  
**Equipo:** Juan David Silva y David Cacua | **PO:** Julián Barney Jaimes Rincón  
**Meta Sprint 1:** Los 5 roles inician sesión y ven solo su menú; los usuarios inactivos no entran; cada usuario cambia su clave; la farmacia tiene su inventario con alertas y los propietarios registran sus mascotas.

| ID Tarea | Historia SDD | Descripción Técnica | Hace | Valida | Est. (h) | Estado |
|---|---|---|---|---|---|---|
| T-01 | Infraestructura | Aprovisionar instancia MySQL 8 en la nube (Railway/Aiven, sin Clever Cloud) y ejecutar `sql/schema.sql` + `sql/data.sql` | Juan David Silva | David Cacua | 3.0 | Hecho |
| T-02 | Infraestructura | Configurar proyecto Maven Spring Boot 3.4 + Java 21 + Thymeleaf + JPA + jBCrypt (`pom.xml` y `application.properties`) | Juan David Silva | David Cacua | 2.0 | Hecho |
| T-03 | MER / JPA | Implementar las 8 entidades JPA (`Rol`, `Usuario`, `Mascota`, `Cita`, `Consulta`, `Medicamento`, `Vacuna`, `DetalleFormula`) y sus enums | Juan David Silva | David Cacua | 4.0 | Hecho |
| T-04 | SDD-01 / SDD-02 | Implementar `RegistroController` y `registro.html` con validación de duplicados y política BCrypt | Juan David Silva | David Cacua | 4.0 | Hecho |
| T-05 | SDD-03 / SDD-05 | Implementar `LoginController`, `login.html` y bloqueo de cuentas `activo = false` | Juan David Silva | David Cacua | 3.5 | Hecho |
| T-06 | SDD-04 | Implementar `PerfilController`, `perfil.html` y `cambiar-clave.html` con verificación de clave actual | David Cacua | Juan David Silva | 3.5 | Hecho |
| T-07 | SDD-06 | Implementar `Permisos`, `AuthInterceptor`, `WebMvcConfig` y fragmentos Thymeleaf (`fragments/base.html`: `cabecera`, `menu`, `alertas`, `pie`) | David Cacua | Juan David Silva | 4.0 | Hecho |
| T-08 | SDD-07 | Implementar `AdminUsuarioController` y `admin/usuarios.html` con validación obligatoria de `tarjeta_profesional` para `VETERINARIO` | Juan David Silva | David Cacua | 4.0 | Hecho |
| T-09 | SDD-08 / SDD-09 | Implementar `FarmaciaController`, `farmacia/medicamentos.html` y `farmacia/alertas.html` (< stock_minimo o vence ≤ 30 días) | David Cacua | Juan David Silva | 4.0 | Hecho |
| T-10 | SDD-10 | Implementar `MascotaController`, `propietario/mascotas.html` y `recepcion/mascotas.html` con generación de código `MAS-####` | David Cacua | Juan David Silva | 4.0 | Hecho |
| T-11 | QA Sprint 1 | Ejecutar matriz de pruebas cruzadas `SDD-01` a `SDD-10` contra MySQL en la nube y registrar evidencias | Ambos (Cruzado) | PO | 6.0 | Listo para probar |

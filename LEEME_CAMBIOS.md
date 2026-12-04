# PetSalud v1.1: migración a tecnología actual (Thymeleaf) + landing nueva

## Qué cambió

### 1. JSP/JSPF → Thymeleaf
JSP es tecnología heredada: Spring Boot ya no la recomienda (obliga a empaquetar WAR y depende de Jasper).
Ahora el proyecto usa **Thymeleaf**, el motor de plantillas oficial de Spring Boot.

| Antes | Ahora |
|---|---|
| `src/main/webapp/WEB-INF/jsp/*.jsp` | `src/main/resources/templates/*.html` |
| `jspf/header.jspf`, `menu.jspf`, `alertas.jspf`, `footer.jspf` | `templates/fragments/base.html` (fragmentos `cabecera`, `menu`, `alertas`, `pie`) |
| `jspf/form-mascota.jspf` | `templates/fragments/form-mascota.html` |
| JSTL (`c:if`, `c:forEach`, `fn:`) | `th:if`, `th:each`, `th:text` (escapa HTML solo) |
| `${ctx}/ruta` | `th:href="@{/ruta}"` |
| `packaging war` + `tomcat-embed-jasper` + JSTL | `packaging jar` + `spring-boot-starter-thymeleaf` |

Los controladores **no cambiaron** (siguen siendo `@Controller` sin `@Service`, sin REST, con `HttpSession` + `HandlerInterceptor`),
así que la Puerta 0 del SDD se mantiene. Solo se agregaron:
- `config/PlantillaAdvice.java`: expone `rolNombre` a las vistas (antes lo hacía `menu.jspf`).
- `Permisos.nombreRol(...)`: nombre amigable del rol.
- `templates/error.html`: página de error amigable (404/500) en lugar de la "Whitelabel Error Page".

Otros cambios: `PetSaludApplication` ya no extiende `SpringBootServletInitializer`; se limpiaron los archivos de Eclipse WTP (`.settings`) que eran solo para JSP.

### 2. Landing page nueva (`/`)
Archivos: `templates/bienvenida.html`, `static/css/landing.css`, `static/js/landing.js`.
- Portada con placa de collar animada, chips flotantes y cifras reales de la base de datos.
- **Pestañas por rol**: qué hace cada uno y qué está disponible hoy o llega después.
- **Recorrido paso a paso** del viaje de una mascota, con avance automático y teclado.
- **Diseña la placa de tu mascota**: vista previa en vivo (nombre, especie, edad, color).
- **Guía de cuidados y vacunas** (perro/gato × cachorro/adulto/senior), con aviso de que es orientativa.
- Seguridad, preguntas frecuentes, llamado final. Modo claro/oscuro, responsive y accesible.

## Cómo ejecutarlo
1. Descomprime el zip y abre **XAMPP → Start MySQL**.
2. phpMyAdmin: importa `sql/schema.sql` y luego `sql/data.sql` (si ya existía la BD `petsalud`, bórrala antes).
3. Spring Tools: **File → Import → Maven → Existing Maven Projects**. Si ya tenías el proyecto importado,
   quítalo del workspace (sin borrar archivos) y vuelve a importarlo; luego clic derecho → **Maven → Update Project (Force Update)**.
4. Clic derecho → **Run As → Spring Boot App** y abre `http://localhost:8080/`.

Usuarios de prueba: ver `README_SPRINT1.md`.

## Qué decir al profesor
- Se migró la capa de vistas a **Thymeleaf** (Spring Boot 3.4 + Java 21), manteniendo la arquitectura MVC de la Puerta 0.
- Al cambiar una regla de la constitución (vistas), el SDD pide actualizar primero el documento: en la Tabla 8 cambia
  «JSP + JSPF + JSTL» por «Thymeleaf con fragmentos», en la Tabla 10 los `.jsp/.jspf` por `.html`, y el pom (Tabla 9).

---

## Entrega final: landing cinematográfica (GSAP + ScrollTrigger)

Archivos nuevos: `static/js/landing-cine.js`, `static/images/mascotas/*.jpg` y bloque nuevo al final de `static/css/landing.css`.

| Efecto | Dónde | Cómo |
|---|---|---|
| Foto que se expande de tarjeta a pantalla completa | Portada | `ScrollTrigger` con `pin` + `scrub` |
| Palabras que se iluminan al hacer scroll | Manifiesto | `scrub` con `stagger` |
| Scroll horizontal con parallax interno en cada foto | Galería «Cuidado integral» | `pin` + `containerAnimation` |
| Foto que se expande al llegar | Cierre | `scrub` |
| Scroll suave | Toda la página | Lenis (opcional) |

- GSAP 3.12.5 + ScrollTrigger vía cdnjs, Lenis vía jsDelivr (necesita internet al abrir la página).
- Si GSAP no carga, o la persona activa «reducir movimiento» en su sistema, la página se muestra completa y estática.
- Para cambiar una foto, reemplaza el archivo con el mismo nombre en `static/images/mascotas/`:
  `hero-cachorro.jpg`, `final-corriendo.jpg`, `galeria-registro.jpg`, `galeria-cuidado.jpg`, `galeria-farmacia.jpg`, `galeria-bienestar.jpg`.
  Recomendado: originales de al menos 1920 px de ancho (las actuales miden ~500 px y se ampliaron).

---

## Versión 3D (diseño de autor)

**Tipografía:** Fraunces (títulos, con cursivas editoriales) + Plus Jakarta Sans (texto), cargadas desde Google Fonts.

**Efectos 3D nuevos en la landing**
- Portada: tarjeta de foto con perspectiva que se endereza al expandirse, esferas «de arcilla» y mini-tarjetas flotantes con parallax según el mouse.
- Cinta animada de especies.
- Franja de cifras con números extruidos y bordes inclinados.
- Carrusel 3D «coverflow» de especies (flechas, teclado, arrastre y toque; autoavance).
- Galería horizontal con fotos inclinadas y relieve.
- Inclinación 3D con brillo (`data-tilt`) en placas, ventanas y tarjetas.
- Botones extruidos que se hunden al presionar.
- Estudio de placa: ahora muestra una foto real según la especie elegida.

**Aplicación interna:** botones con volumen y elevación 3D en tarjetas (`petsalud.css`, sección «Capa 3D»).

**Fotos usadas** (`static/images/mascotas/`): perros, gatos, cuyes y conejo. Las fotos de ~190 px (gato naranja, perro y gato, conejo) se usan solo en tamaños pequeños.
No se usaron: beagle en baño, gatito en torre, gato naranja pequeño sobre pasto verde y las fotos con marca de agua.
Verifica la licencia de la foto de iStock (gato durmiendo) antes de la entrega final.

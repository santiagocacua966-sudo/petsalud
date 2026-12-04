# Cómo subir PetSalud a la nube (gratis)

**Combinación recomendada**

| Pieza | Servicio | Por qué |
|---|---|---|
| Aplicación (Spring Boot) | **Render**, plan Free, con Docker | Gratis, HTTPS automático, se despliega desde GitHub |
| Base de datos | **TiDB Cloud Starter** | Gratis, acepta conexiones externas, habla el protocolo de MySQL |

> **Por qué no InfinityFree:** es hosting para PHP, no ejecuta Java, y su MySQL gratis no acepta conexiones externas.
> **Por qué no Aiven / PlanetScale:** ya no tienen MySQL gratis.

Los planes gratis cambian seguido: revisa los límites en la pantalla de cada servicio al registrarte.

---

## Lo que debes saber antes (límites reales del plan gratis)

- **Render Free se duerme tras 15 minutos sin visitas** y tarda cerca de 1 a 3 minutos en despertar (Spring Boot debe arrancar de nuevo). Tiene 512 MB de RAM y poca CPU. Ya dejé la configuración ajustada para esto.
- **TiDB Starter se «duerme» cuando no se usa** y la primera consulta puede tardar unos segundos. Es compatible con MySQL, pero **no es MySQL**: si algo falla en el arranque, mira la sección *Problemas comunes*.
- Las **sesiones** viven en memoria: si Render reinicia la app, hay que volver a iniciar sesión.
- El proyecto trae usuarios de prueba con contraseña conocida (`PetSalud2026`). Para una demostración académica está bien; **no uses datos reales**.

---

## Paso 1. Subir el proyecto a GitHub

1. Crea una cuenta en https://github.com (si no tienes).
2. Crea un repositorio nuevo llamado `petsalud` (puede ser privado).
3. En la carpeta del proyecto, abre una terminal y ejecuta:

```bash
git init
git add .
git commit -m "PetSalud listo para la nube"
git branch -M main
git remote add origin https://github.com/TU_USUARIO/petsalud.git
git push -u origin main
```

(Si prefieres, en la web del repositorio usa **Add file → Upload files** y sube todo el contenido de la carpeta, **sin** la carpeta `target`.)

> Nunca subas contraseñas. En este proyecto no hay ninguna dentro del código: las de la base de datos se escriben en Render (Paso 3).

---

## Paso 2. Crear la base de datos en TiDB Cloud

1. Entra a https://tidbcloud.com y crea una cuenta (sin tarjeta).
2. Crea una instancia **Starter** (la gratis). Elige la región más cercana a la de Render (por ejemplo, Virginia/US East) para que responda más rápido.
3. Entra a la instancia y pulsa **Connect**. Genera la contraseña y **guarda estos datos**:
   - **Host**, algo como `gateway01.us-east-1.prod.aws.tidbcloud.com`
   - **Puerto**: `4000`
   - **Usuario**, algo como `3pTAoNNegb47Uc8.root` (lleva un prefijo; cópialo completo)
   - **Contraseña**
4. Abre el **SQL Editor** de la instancia (el nombre del menú puede variar).
5. Pega **todo** el contenido del archivo `sql/nube_petsalud_completo.sql` y ejecútalo.
   Crea la base `petsalud`, las tablas y los datos de prueba.
6. Comprueba que funcionó:

```sql
USE petsalud;
SELECT COUNT(*) FROM usuarios;   -- debe dar 7
SELECT nombre_rol FROM roles;    -- 5 roles
```

> Si el editor no deja ejecutar varios comandos juntos, ejecuta primero `sql/schema.sql` y luego `sql/data.sql`, o usa el cliente `mysql`:
> `mysql -h HOST -P 4000 -u USUARIO -p --ssl-mode=VERIFY_IDENTITY < sql/nube_petsalud_completo.sql`

---

## Paso 3. Publicar la aplicación en Render

1. Entra a https://render.com y crea la cuenta con tu GitHub.
2. Pulsa **New + → Blueprint**, elige el repositorio `petsalud` y confirma. Render lee `render.yaml`.
   (Alternativa manual: **New + → Web Service**, repositorio `petsalud`, **Runtime: Docker**, **Instance type: Free**.)
3. Cuando pida las variables de entorno, escribe:

| Variable | Valor |
|---|---|
| `DB_URL` | `jdbc:mysql://HOST:4000/petsalud?sslMode=VERIFY_IDENTITY&serverTimezone=America/Bogota&useUnicode=true&characterEncoding=UTF-8&connectionCollation=utf8mb4_unicode_ci` |
| `DB_USER` | el usuario completo de TiDB (con el prefijo) |
| `DB_PASSWORD` | la contraseña que generaste |

   Cambia `HOST` por el host real de TiDB.
4. Pulsa **Deploy**. La primera vez tarda varios minutos (compila con Maven).
5. Cuando diga **Live**, abre la dirección que termina en `.onrender.com`.

---

## Paso 4. Probar

1. Abre la dirección: debe verse la landing.
2. Entra a **Iniciar sesión** con `admin@petsalud.com` / `PetSalud2026`.
3. Prueba un usuario de cada rol (ver `README_SPRINT1.md`) y registra una mascota.

---

## Paso 5 (opcional). Que no se duerma durante la sustentación

1. Crea una cuenta gratis en https://uptimerobot.com.
2. Añade un monitor **HTTP(s)** a `https://TU-APP.onrender.com/login` con intervalo de 5 minutos.

Render da 750 horas gratis al mes, suficiente para un servicio encendido todo el mes. Aun así, **abre la página unos minutos antes** de presentar.

---

## Problemas comunes

| Síntoma en los registros (Logs) de Render | Qué hacer |
|---|---|
| `Communications link failure` o error de SSL | Cambia `sslMode=VERIFY_IDENTITY` por `sslMode=REQUIRED` en `DB_URL`. |
| `Access denied for user` | El usuario debe ir **completo, con el prefijo** de TiDB. Revisa la contraseña. |
| `Schema-validation: wrong column type` o similar | Añade la variable `SPRING_JPA_HIBERNATE_DDL_AUTO` = `none` y vuelve a desplegar. Cuéntame el mensaje exacto. |
| `Killed` / `OutOfMemoryError` | Baja `-Xmx300m` a `-Xmx256m` en el `Dockerfile`. |
| La app tarda mucho en abrir | Es el despertar del plan gratis. Espera 1 a 3 minutos. |
| Las tildes salen dañadas (`SofÃ­a`) | Vuelve a importar el SQL (empieza con `SET NAMES utf8mb4`). |

---

## Plan B

- **Google Cloud Run:** más memoria y mejor rendimiento, pero pide tarjeta de crédito al registrarte.
- **Oracle Cloud (Always Free):** una máquina virtual gratis donde puedes correr la app **y** un MySQL real en Docker. Es la más potente, pero exige tarjeta para verificar identidad y más conocimientos de servidores.

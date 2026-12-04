/* =========================================================================
   PetSalud · Interacciones de la página de aterrizaje (JavaScript puro)
   Mejora progresiva: sin JS la página se lee igual (solo faltan las animaciones).
   ========================================================================= */
(function () {
    "use strict";

    var $ = function (s, c) { return (c || document).querySelector(s); };
    var $$ = function (s, c) { return Array.prototype.slice.call((c || document).querySelectorAll(s)); };
    var reducir = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    /* ---------- Aparecer al hacer scroll ---------- */
    var revelables = $$(".lp-rev");
    if ("IntersectionObserver" in window) {
        var obs = new IntersectionObserver(function (entradas) {
            entradas.forEach(function (e) {
                if (e.isIntersecting) { e.target.classList.add("visto"); obs.unobserve(e.target); }
            });
        }, { threshold: 0.12, rootMargin: "0px 0px -40px 0px" });
        revelables.forEach(function (el) { obs.observe(el); });
    } else {
        revelables.forEach(function (el) { el.classList.add("visto"); });
    }

    /* ---------- Enlace activo del menú según la sección visible ---------- */
    var enlaces = $$(".lp-enlaces a");
    if ("IntersectionObserver" in window && enlaces.length) {
        var obsNav = new IntersectionObserver(function (entradas) {
            entradas.forEach(function (e) {
                if (!e.isIntersecting) return;
                enlaces.forEach(function (a) { a.classList.toggle("activo", a.getAttribute("href") === "#" + e.target.id); });
            });
        }, { rootMargin: "-45% 0px -50% 0px" });
        enlaces.forEach(function (a) {
            var sec = $(a.getAttribute("href"));
            if (sec) obsNav.observe(sec);
        });
    }

    /* ---------- Pestañas accesibles (roles y recorrido) ----------
       Funciona con flechas del teclado, Inicio y Fin. */
    function activar(tabs, paneles, i) {
        tabs.forEach(function (t, k) {
            var sel = k === i;
            t.setAttribute("aria-selected", sel ? "true" : "false");
            t.tabIndex = sel ? 0 : -1;
        });
        paneles.forEach(function (p, k) { p.hidden = k !== i; });
    }
    function preparar(tabs, paneles, alCambiar) {
        tabs.forEach(function (t, i) {
            t.addEventListener("click", function () { activar(tabs, paneles, i); if (alCambiar) alCambiar(i, true); });
            t.addEventListener("keydown", function (e) {
                var n = tabs.length, j = null;
                if (e.key === "ArrowRight" || e.key === "ArrowDown") j = (i + 1) % n;
                else if (e.key === "ArrowLeft" || e.key === "ArrowUp") j = (i - 1 + n) % n;
                else if (e.key === "Home") j = 0;
                else if (e.key === "End") j = n - 1;
                if (j === null) return;
                e.preventDefault();
                activar(tabs, paneles, j); tabs[j].focus();
                if (alCambiar) alCambiar(j, true);
            });
        });
        activar(tabs, paneles, 0);
    }

    var roles = $("[data-tabs]");
    if (roles) preparar($$('[role="tab"]', roles), $$('[role="tabpanel"]', roles));

    /* ---------- Recorrido de Toby con avance automático ---------- */
    var ruta = $("[data-ruta]");
    if (ruta) {
        var pasos = $$('[role="tab"]', ruta), detalles = $$('[role="tabpanel"]', ruta);
        var progreso = $("[data-ruta-progreso]", ruta);
        var btnAuto = $("[data-ruta-auto]", ruta);
        var actual = 0, auto = !reducir, timer = null;

        var pintar = function (i) {
            actual = i;
            pasos.forEach(function (p, k) { p.classList.toggle("hecho", k < i); });
            if (progreso) progreso.style.width = (i / (pasos.length - 1) * 100) + "%";
        };
        var ir = function (i) {
            var n = pasos.length;
            i = (i + n) % n;
            activar(pasos, detalles, i);
            pintar(i);
        };
        var pintarBoton = function () {
            btnAuto.setAttribute("aria-pressed", auto ? "true" : "false");
            btnAuto.querySelector("i").className = auto ? "bi bi-pause-fill" : "bi bi-play-fill";
            btnAuto.querySelector("span").textContent = auto ? "Pausar" : "Reproducir";
        };
        var programar = function () {
            clearInterval(timer);
            if (auto) timer = setInterval(function () { ir(actual + 1); }, 6000);
        };

        preparar(pasos, detalles, function (i, manual) {
            pintar(i);
            if (manual) { auto = false; pintarBoton(); clearInterval(timer); }
        });
        $("[data-ruta-anterior]", ruta).addEventListener("click", function () { auto = false; pintarBoton(); clearInterval(timer); ir(actual - 1); });
        $("[data-ruta-siguiente]", ruta).addEventListener("click", function () { auto = false; pintarBoton(); clearInterval(timer); ir(actual + 1); });
        btnAuto.addEventListener("click", function () { auto = !auto; pintarBoton(); programar(); });

        // Solo avanza solo cuando la sección está a la vista
        if ("IntersectionObserver" in window) {
            new IntersectionObserver(function (e) {
                if (e[0].isIntersecting) programar(); else clearInterval(timer);
            }, { threshold: 0.3 }).observe(ruta);
        }
        pintar(0); pintarBoton();
    }

    /* ---------- Estudio de la placa (vista previa en vivo) ---------- */
    var estudio = $("[data-estudio]");
    if (estudio) {
        var tag = $("[data-e-tag]", estudio), foto = $("[data-e-foto]", estudio), tituloPlaca = $("[data-e-titulo]", estudio);
        var datoEsp = $("[data-e-dato-especie]", estudio), datoEdad = $("[data-e-dato-edad]", estudio), cta = $("[data-e-cta]", estudio);
        var inNombre = $("[data-e-nombre]", estudio), inNac = $("[data-e-nacimiento]", estudio);
        var NOMBRES = { PERRO: "Perro", GATO: "Gato", AVE: "Ave", ROEDOR: "Roedor", OTRO: "Otro" };
        inNac.max = new Date().toISOString().slice(0, 10);

        var edad = function (iso) {
            if (!iso) return "Sin dato";
            var p = iso.split("-"), n = new Date(+p[0], +p[1] - 1, +p[2]), h = new Date();
            if (isNaN(n) || n > h) return "Sin dato";
            var meses = (h.getFullYear() - n.getFullYear()) * 12 + h.getMonth() - n.getMonth() - (h.getDate() < n.getDate() ? 1 : 0);
            if (meses < 1) return "Recién nacido";
            if (meses < 12) return meses + (meses === 1 ? " mes" : " meses");
            var a = Math.floor(meses / 12), m = meses % 12;
            return a + (a === 1 ? " año" : " años") + (m ? " y " + m + (m === 1 ? " mes" : " meses") : "");
        };
        var pintarPlaca = function (saltar) {
            var nombre = inNombre.value.trim();
            tituloPlaca.textContent = nombre || "Tu mascota";
            cta.textContent = nombre ? "Registrar a " + nombre : "Registrar a mi mascota";
            var esp = $('input[name="lpEspecie"]:checked', estudio);
            var url = esp.getAttribute("data-foto");
            foto.textContent = "";
            if (url) {
                var im = document.createElement("img");
                im.src = url; im.alt = ""; im.style.objectPosition = esp.getAttribute("data-pos") || "50% 50%";
                foto.classList.remove("es-emoji"); foto.appendChild(im);
            } else {
                foto.classList.add("es-emoji"); foto.textContent = esp.getAttribute("data-emoji");
            }
            datoEsp.textContent = NOMBRES[esp.value];
            datoEdad.textContent = edad(inNac.value);
            tag.setAttribute("data-color", $('input[name="lpColor"]:checked', estudio).value);
            if (saltar && !reducir) { foto.classList.remove("salto"); void foto.offsetWidth; foto.classList.add("salto"); }
        };
        inNombre.addEventListener("input", function () { pintarPlaca(false); });
        inNac.addEventListener("input", function () { pintarPlaca(false); });
        $$('input[name="lpEspecie"]', estudio).forEach(function (r) { r.addEventListener("change", function () { pintarPlaca(true); }); });
        $$('input[name="lpColor"]', estudio).forEach(function (r) { r.addEventListener("change", function () { pintarPlaca(false); }); });
        pintarPlaca(false);
    }

    /* ---------- Guía de cuidados y vacunas ---------- */
    var guia = $("[data-guia]");
    if (guia) {
        var I = { vac: "bi-shield-plus", par: "bi-bug", rab: "bi-virus", chk: "bi-clipboard2-pulse", die: "bi-egg-fried", den: "bi-emoji-smile" };
        var DATOS = {
            perro: {
                cachorro: { t: "Perro cachorro (hasta ~1 año)", i: [
                    [I.vac, "Vacuna polivalente", "La primera dosis suele ponerse hacia las 6 a 8 semanas, con refuerzos cada 3 a 4 semanas hasta cerca de las 16 semanas."],
                    [I.rab, "Antirrábica", "Suele aplicarse desde los 3 meses, con refuerzo anual."],
                    [I.par, "Desparasitación", "Frecuente en las primeras semanas; tu veterinario define el esquema según el peso."],
                    [I.die, "Alimentación", "Concentrado para cachorros, en varias porciones pequeñas al día."]
                ] },
                adulto: { t: "Perro adulto", i: [
                    [I.vac, "Refuerzo de vacunas", "Normalmente anual, según el protocolo que indique tu veterinario."],
                    [I.rab, "Antirrábica", "Refuerzo anual."],
                    [I.par, "Desparasitación", "Interna y externa de forma periódica, a menudo cada 3 meses."],
                    [I.chk, "Chequeo", "Una revisión al año ayuda a vigilar el peso, la piel y el corazón."]
                ] },
                senior: { t: "Perro senior (según talla, desde ~7 años)", i: [
                    [I.chk, "Chequeo más frecuente", "Suele recomendarse cada 6 meses, con exámenes de sangre si el veterinario lo indica."],
                    [I.vac, "Vacunas", "Se mantienen al día, ajustadas a su estado de salud."],
                    [I.den, "Boca y articulaciones", "Revisa dientes, movilidad y peso con regularidad."],
                    [I.die, "Alimentación", "Dietas para su edad, bajo orientación profesional."]
                ] }
            },
            gato: {
                cachorro: { t: "Gatito (hasta ~1 año)", i: [
                    [I.vac, "Triple felina", "Suele iniciarse hacia las 8 semanas, con refuerzos cada 3 a 4 semanas hasta cerca de las 16 semanas."],
                    [I.rab, "Antirrábica", "Suele aplicarse desde los 3 meses, con refuerzo anual."],
                    [I.par, "Desparasitación", "Frecuente en las primeras semanas; el veterinario indica el esquema."],
                    [I.chk, "Leucemia felina", "Se evalúa según si el gato sale de casa o convive con otros gatos."]
                ] },
                adulto: { t: "Gato adulto", i: [
                    [I.vac, "Refuerzo de vacunas", "Normalmente anual, según el protocolo de tu veterinario."],
                    [I.rab, "Antirrábica", "Refuerzo anual."],
                    [I.par, "Desparasitación", "Periódica, a menudo cada 3 meses."],
                    [I.chk, "Chequeo", "Una revisión al año; vigila peso, boca y consumo de agua."]
                ] },
                senior: { t: "Gato senior (desde ~7 años)", i: [
                    [I.chk, "Chequeo cada 6 meses", "Los riñones y la tiroides merecen atención; el veterinario indica los exámenes."],
                    [I.vac, "Vacunas", "Se mantienen al día según su estilo de vida y salud."],
                    [I.den, "Boca", "Los problemas dentales son comunes: revisa su aliento y apetito."],
                    [I.die, "Agua y alimentación", "Fomenta que beba agua y sigue la dieta que indique el veterinario."]
                ] }
            }
        };
        var estado = { especie: "perro", etapa: "cachorro" };
        var titulo = $("[data-guia-titulo]", guia), lista = $("[data-guia-lista]", guia), caja = $(".lp-guia-resultado", guia);

        var pintarGuia = function () {
            var d = DATOS[estado.especie][estado.etapa];
            titulo.textContent = d.t;
            lista.innerHTML = "";
            d.i.forEach(function (it) {
                var li = document.createElement("li");
                var ico = document.createElement("span"); ico.className = "ico";
                var ic = document.createElement("i"); ic.className = "bi " + it[0]; ico.appendChild(ic);
                var txt = document.createElement("div");
                var b = document.createElement("b"); b.textContent = it[1];
                var s = document.createElement("span"); s.textContent = it[2];
                txt.appendChild(b); txt.appendChild(s);
                li.appendChild(ico); li.appendChild(txt);
                lista.appendChild(li);
            });
            caja.classList.remove("cambia"); void caja.offsetWidth; caja.classList.add("cambia");
        };
        var grupo = function (selector, clave, atributo) {
            var botones = $$(selector, guia);
            botones.forEach(function (b) {
                b.addEventListener("click", function () {
                    botones.forEach(function (x) { x.setAttribute("aria-checked", x === b ? "true" : "false"); });
                    estado[clave] = b.getAttribute(atributo);
                    pintarGuia();
                });
            });
        };
        grupo(".lp-conmutador button", "especie", "data-especie");
        grupo(".lp-etapas button", "etapa", "data-etapa");
        pintarGuia();
    }

    /* =====================================================================
       CAPA 3D (JavaScript puro, no depende de GSAP)
       ===================================================================== */
    var puntero = window.matchMedia && window.matchMedia("(hover: hover) and (pointer: fine)").matches;

    /* ---------- Inclinación 3D con brillo al pasar el mouse ---------- */
    if (puntero && !reducir) {
        $$("[data-tilt]").forEach(function (el) {
            var max = el.classList.contains("lp-tag") ? 11 : 6, raf = null;
            el.addEventListener("pointermove", function (e) {
                if (raf) return;
                raf = requestAnimationFrame(function () {
                    raf = null;
                    var r = el.getBoundingClientRect();
                    var px = (e.clientX - r.left) / r.width - 0.5, py = (e.clientY - r.top) / r.height - 0.5;
                    el.classList.add("moviendo");
                    el.style.setProperty("--tx", (px * max * 2).toFixed(2) + "deg");
                    el.style.setProperty("--ty", (-py * max * 2).toFixed(2) + "deg");
                    el.style.setProperty("--gx", ((px + 0.5) * 100).toFixed(0) + "%");
                    el.style.setProperty("--gy", ((py + 0.5) * 100).toFixed(0) + "%");
                    el.style.setProperty("--glare", "0.9");
                });
            });
            el.addEventListener("pointerleave", function () {
                el.classList.remove("moviendo");
                el.style.setProperty("--tx", "0deg"); el.style.setProperty("--ty", "0deg"); el.style.setProperty("--glare", "0");
            });
        });
    }

    /* ---------- Parallax de la portada con el mouse (esferas y mini-tarjetas) ---------- */
    var pinPortada = $(".lp-cine-pin");
    if (pinPortada && puntero && !reducir) {
        var rafP = null;
        pinPortada.addEventListener("pointermove", function (e) {
            if (rafP) return;
            rafP = requestAnimationFrame(function () {
                rafP = null;
                var r = pinPortada.getBoundingClientRect();
                pinPortada.style.setProperty("--mx", (((e.clientX - r.left) / r.width - 0.5) * 2).toFixed(3));
                pinPortada.style.setProperty("--my", (((e.clientY - r.top) / r.height - 0.5) * 2).toFixed(3));
            });
        });
        pinPortada.addEventListener("pointerleave", function () { pinPortada.style.setProperty("--mx", "0"); pinPortada.style.setProperty("--my", "0"); });
    }

    /* ---------- Carrusel 3D de especies ---------- */
    var cf = $("[data-cf]");
    if (cf) {
        var cartas = $$("[data-cf-carta]", cf), n = cartas.length, act = 0, timerCf = null, autoCf = !reducir, huboArrastre = false;
        var cajaPuntos = $("[data-cf-puntos]", cf), vivo = $("[data-cf-vivo]", cf), escenaCf = $(".lp-cf-escena", cf);
        var puntos = cartas.map(function (c, i) {
            var b = document.createElement("button");
            b.type = "button"; b.setAttribute("aria-label", "Ir a la especie " + (i + 1));
            b.addEventListener("click", function () { parar(); ir(i); });
            cajaPuntos.appendChild(b); return b;
        });
        var lejos = n >= 6 ? 2 : 1;
        var pintarCf = function () {
            cartas.forEach(function (c, i) {
                var o = i - act;
                if (o > n / 2) o -= n; else if (o < -n / 2) o += n;
                var a = Math.abs(o);
                c.style.setProperty("--o", o); c.style.setProperty("--a", Math.min(a, 3));
                c.classList.toggle("activa", o === 0);
                if (a > lejos) c.setAttribute("data-lejos", ""); else c.removeAttribute("data-lejos");
                c.setAttribute("aria-hidden", o === 0 ? "false" : "true");
            });
            puntos.forEach(function (p, i) { p.classList.toggle("activo", i === act); });
            if (vivo) vivo.textContent = $("h3", cartas[act]).textContent + ", " + (act + 1) + " de " + n;
        };
        var ir = function (i) { act = (i + n) % n; pintarCf(); };
        var parar = function () { autoCf = false; clearInterval(timerCf); };
        var programarCf = function () { clearInterval(timerCf); if (autoCf) timerCf = setInterval(function () { ir(act + 1); }, 5200); };

        $("[data-cf-prev]", cf).addEventListener("click", function () { parar(); ir(act - 1); });
        $("[data-cf-next]", cf).addEventListener("click", function () { parar(); ir(act + 1); });
        cartas.forEach(function (c, i) { c.addEventListener("click", function () { if (!huboArrastre && i !== act) { parar(); ir(i); } }); });
        cf.addEventListener("keydown", function (e) {
            if (e.key === "ArrowRight") { e.preventDefault(); parar(); ir(act + 1); }
            else if (e.key === "ArrowLeft") { e.preventDefault(); parar(); ir(act - 1); }
        });
        // Arrastrar o deslizar
        var x0 = null;
        escenaCf.addEventListener("pointerdown", function (e) { x0 = e.clientX; huboArrastre = false; escenaCf.classList.add("arrastrando"); });
        window.addEventListener("pointerup", function (e) {
            if (x0 === null) return;
            var dx = e.clientX - x0; x0 = null; escenaCf.classList.remove("arrastrando");
            if (Math.abs(dx) > 45) { huboArrastre = true; parar(); ir(dx < 0 ? act + 1 : act - 1); setTimeout(function () { huboArrastre = false; }, 60); }
        });
        cf.addEventListener("pointerenter", function () { clearInterval(timerCf); });
        cf.addEventListener("pointerleave", programarCf);
        if ("IntersectionObserver" in window) {
            new IntersectionObserver(function (en) { if (en[0].isIntersecting) programarCf(); else clearInterval(timerCf); }, { threshold: 0.35 }).observe(cf);
        }
        pintarCf();
    }
})();

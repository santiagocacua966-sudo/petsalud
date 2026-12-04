/* =========================================================================
   PetSalud · Interacciones de la interfaz (JavaScript puro, sin librerías)
   Todo es "mejora progresiva": si el JS falla, los formularios siguen
   funcionando y el servidor sigue validando todas las reglas del SDD.
   ========================================================================= */
(function () {
    "use strict";

    var $ = function (sel, ctx) { return (ctx || document).querySelector(sel); };
    var $$ = function (sel, ctx) { return Array.prototype.slice.call((ctx || document).querySelectorAll(sel)); };
    var reducirMovimiento = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    var MESES = ["ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"];

    /* ---------- Tema claro / oscuro ---------- */
    function guardarTema(t) { try { localStorage.setItem("ps-tema", t); } catch (e) { /* sin almacenamiento */ } }
    function pintarBotonesTema() {
        var oscuro = document.documentElement.getAttribute("data-theme") === "dark";
        $$("[data-tema]").forEach(function (b) {
            b.innerHTML = oscuro ? '<i class="bi bi-sun"></i>' : '<i class="bi bi-moon-stars"></i>';
            b.setAttribute("aria-label", oscuro ? "Cambiar a modo claro" : "Cambiar a modo oscuro");
            b.title = b.getAttribute("aria-label");
        });
    }
    $$("[data-tema]").forEach(function (b) {
        b.addEventListener("click", function () {
            var nuevo = document.documentElement.getAttribute("data-theme") === "dark" ? "light" : "dark";
            document.documentElement.setAttribute("data-theme", nuevo);
            guardarTema(nuevo);
            pintarBotonesTema();
        });
    });
    pintarBotonesTema();

    /* ---------- Menú lateral (móvil) y enlace activo ---------- */
    $$("[data-menu]").forEach(function (b) {
        b.addEventListener("click", function () { document.body.classList.toggle("menu-abierto"); });
    });
    var velo = $(".ps-velo");
    if (velo) velo.addEventListener("click", function () { document.body.classList.remove("menu-abierto"); });

    var ruta = window.location.pathname;
    var mejor = null;
    $$(".ps-nav a[href]").forEach(function (a) {
        var href = a.getAttribute("href");
        if (ruta === href || ruta.indexOf(href + "/") === 0) {
            if (!mejor || href.length > mejor.getAttribute("href").length) mejor = a;
        }
    });
    if (mejor) { mejor.classList.add("activo"); mejor.setAttribute("aria-current", "page"); }

    /* ---------- Saludo, fecha y reloj ---------- */
    var saludo = $("[data-saludo]");
    if (saludo) {
        var h = new Date().getHours();
        saludo.textContent = (h < 12 ? "Buenos días" : h < 19 ? "Buenas tardes" : "Buenas noches") + saludo.getAttribute("data-saludo");
    }
    var reloj = $("[data-reloj]");
    function tic() {
        var d = new Date();
        var dias = ["domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado"];
        reloj.textContent = dias[d.getDay()] + " " + d.getDate() + " de " + MESES[d.getMonth()] + " · " +
            String(d.getHours()).padStart(2, "0") + ":" + String(d.getMinutes()).padStart(2, "0");
    }
    if (reloj) { tic(); setInterval(tic, 30000); }

    /* ---------- Iniciales en los avatares ---------- */
    $$("[data-iniciales]").forEach(function (el) {
        var partes = (el.getAttribute("data-iniciales") || "").replace(/^(Dra?\.)\s*/i, "").trim().split(/\s+/);
        el.textContent = ((partes[0] || "?").charAt(0) + (partes.length > 1 ? partes[partes.length > 2 ? 2 : 1].charAt(0) : "")).toUpperCase();
    });

    /* ---------- Contadores que suben ---------- */
    $$("[data-contar]").forEach(function (el) {
        var fin = parseInt(el.getAttribute("data-contar"), 10) || 0;
        if (reducirMovimiento || fin === 0) { el.textContent = fin; return; }
        var inicio = null, dur = 1100;
        function paso(t) {
            if (!inicio) inicio = t;
            var p = Math.min((t - inicio) / dur, 1);
            el.textContent = Math.round(fin * (1 - Math.pow(1 - p, 3)));
            if (p < 1) requestAnimationFrame(paso);
        }
        requestAnimationFrame(paso);
    });

    /* ---------- Fechas legibles y días restantes ---------- */
    function aFecha(iso) {
        var p = (iso || "").split("-");
        return p.length === 3 ? new Date(+p[0], +p[1] - 1, +p[2]) : null;
    }
    function hoy() { var d = new Date(); d.setHours(0, 0, 0, 0); return d; }
    function diasHasta(iso) { var f = aFecha(iso); return f ? Math.round((f - hoy()) / 86400000) : null; }

    $$("[data-fecha]").forEach(function (el) {
        var f = aFecha(el.getAttribute("data-fecha"));
        if (f) el.textContent = f.getDate() + " " + MESES[f.getMonth()] + " " + f.getFullYear();
    });
    $$("[data-dias]").forEach(function (el) {
        var n = diasHasta(el.getAttribute("data-dias"));
        if (n === null) return;
        var num = el.querySelector("b"), txt = el.querySelector("small");
        if (n < 0) { num.textContent = Math.abs(n); txt.textContent = Math.abs(n) === 1 ? "día vencido" : "días vencido"; }
        else if (n === 0) { num.textContent = "Hoy"; txt.textContent = "vence"; }
        else { num.textContent = n; txt.textContent = n === 1 ? "día restante" : "días restantes"; }
    });
    function edadTexto(iso) {
        var f = aFecha(iso); if (!f) return "Sin dato";
        var h = hoy(), meses = (h.getFullYear() - f.getFullYear()) * 12 + (h.getMonth() - f.getMonth());
        if (h.getDate() < f.getDate()) meses--;
        if (meses < 0) return "Sin dato";
        if (meses < 12) return meses + (meses === 1 ? " mes" : " meses");
        var a = Math.floor(meses / 12);
        return a + (a === 1 ? " año" : " años");
    }
    $$("[data-edad]").forEach(function (el) { el.textContent = edadTexto(el.getAttribute("data-edad")); });

    /* ---------- Barras de stock ---------- */
    $$("[data-stock]").forEach(function (barra) {
        var actual = +barra.getAttribute("data-stock"), minimo = +barra.getAttribute("data-minimo") || 1;
        var pct = Math.max(4, Math.min(100, actual / (minimo * 2) * 100));
        if (actual < minimo) barra.classList.add("bajo");
        requestAnimationFrame(function () { barra.firstElementChild.style.width = pct + "%"; });
    });

    /* ---------- Avisos flotantes ---------- */
    function cerrarAviso(a) {
        if (!a || a.classList.contains("saliendo")) return;
        a.classList.add("saliendo");
        setTimeout(function () { a.remove(); }, 350);
    }
    $$(".aviso").forEach(function (a) {
        var b = a.querySelector("button");
        if (b) b.addEventListener("click", function () { cerrarAviso(a); });
        if (a.classList.contains("exito")) setTimeout(function () { cerrarAviso(a); }, 6000);
    });

    /* ---------- Buscador y filtros de tablas / tarjetas ---------- */
    $$("[data-filtrar]").forEach(function (zona) {
        var objetivo = $(zona.getAttribute("data-filtrar"));
        if (!objetivo) return;
        var items = $$("[data-item]", objetivo);
        var input = $("input[type=search]", zona);
        var vacio = $(zona.getAttribute("data-vacio") || "#nada");
        var filtro = { campo: null, valor: null };

        function normal(t) { return (t || "").toLowerCase().normalize("NFD").replace(/[̀-ͯ]/g, ""); }
        items.forEach(function (it) { it._texto = normal(it.textContent); });

        function aplicar() {
            var q = normal(input ? input.value.trim() : "");
            var visibles = 0;
            items.forEach(function (it) {
                var okTexto = !q || it._texto.indexOf(q) !== -1;
                var okChip = !filtro.campo || (it.getAttribute("data-" + filtro.campo) || "").split(" ").indexOf(filtro.valor) !== -1;
                var ver = okTexto && okChip;
                it.classList.toggle("oculta", !ver);
                it.hidden = !ver;
                if (ver) visibles++;
            });
            if (vacio) vacio.classList.toggle("visible", visibles === 0);
        }
        if (input) input.addEventListener("input", aplicar);

        $$(".chip", zona).forEach(function (chip) {
            var campo = chip.getAttribute("data-campo"), valor = chip.getAttribute("data-valor");
            if (campo && valor) {
                var n = items.filter(function (it) { return (it.getAttribute("data-" + campo) || "").split(" ").indexOf(valor) !== -1; }).length;
                var span = document.createElement("span"); span.className = "n"; span.textContent = n; chip.appendChild(span);
            } else {
                var s2 = document.createElement("span"); s2.className = "n"; s2.textContent = items.length; chip.appendChild(s2);
            }
            chip.addEventListener("click", function () {
                $$(".chip", zona).forEach(function (c) { c.classList.remove("activo"); c.setAttribute("aria-pressed", "false"); });
                chip.classList.add("activo"); chip.setAttribute("aria-pressed", "true");
                filtro = { campo: campo, valor: valor };
                aplicar();
            });
        });
    });

    /* ---------- Mostrar / ocultar contraseña ---------- */
    $$(".ver-clave").forEach(function (b) {
        b.addEventListener("click", function () {
            var input = b.parentElement.querySelector("input");
            var mostrar = input.type === "password";
            input.type = mostrar ? "text" : "password";
            b.innerHTML = mostrar ? '<i class="bi bi-eye-slash"></i>' : '<i class="bi bi-eye"></i>';
            b.setAttribute("aria-label", mostrar ? "Ocultar contraseña" : "Mostrar contraseña");
        });
    });

    /* ---------- Medidor de seguridad de la contraseña (reglas del SDD-01) ---------- */
    $$("[data-medidor]").forEach(function (medidor) {
        var input = document.getElementById(medidor.getAttribute("data-medidor"));
        if (!input) return;
        var barras = $$(".medidor-barras span", medidor);
        var reglas = {
            largo: function (v) { return v.length >= 8; },
            mayus: function (v) { return /[A-ZÁÉÍÓÚÑ]/.test(v); },
            numero: function (v) { return /\d/.test(v); },
            extra: function (v) { return /[^A-Za-z0-9]/.test(v) || v.length >= 12; }
        };
        var colores = ["#b4455a", "#e9b44c", "#7aa95c", "#3f8f5e"];
        function revisar() {
            var v = input.value, puntos = 0;
            Object.keys(reglas).forEach(function (k) {
                var ok = reglas[k](v);
                var li = medidor.querySelector('[data-regla="' + k + '"]');
                if (li) li.classList.toggle("ok", ok);
                if (ok) puntos++;
            });
            barras.forEach(function (b, i) { b.style.backgroundColor = v && i < puntos ? colores[puntos - 1] : ""; });
        }
        input.addEventListener("input", revisar);
        revisar();
    });

    /* ---------- Confirmación de contraseña en vivo ---------- */
    $$("[data-igual-a]").forEach(function (conf) {
        var original = document.getElementById(conf.getAttribute("data-igual-a"));
        var aviso = document.getElementById(conf.getAttribute("data-aviso"));
        function revisar() {
            if (!conf.value) { if (aviso) aviso.textContent = ""; conf.setCustomValidity(""); return; }
            var ok = conf.value === original.value;
            conf.setCustomValidity(ok ? "" : "Las contraseñas no coinciden");
            if (aviso) {
                aviso.textContent = ok ? "✓ Las contraseñas coinciden" : "Las contraseñas no coinciden";
                aviso.style.color = ok ? "var(--hoja)" : "var(--ciruela)";
            }
        }
        conf.addEventListener("input", revisar);
        original.addEventListener("input", revisar);
    });

    /* ---------- Validación en vivo de cada campo (espejo de las reglas del servidor) ---------- */
    $$("form[data-validar]").forEach(function (form) {
        var campos = $$("input:not([type=hidden]):not([type=checkbox]), select", form);
        function marcar(c) {
            if (!c.value && !c.required) { c.classList.remove("is-invalid", "is-valid"); return; }
            var ok = c.checkValidity();
            c.classList.toggle("is-invalid", !ok);
            c.classList.toggle("is-valid", ok && c.type !== "password" && !!c.value);
            var fb = c.closest("div") && c.closest("div").querySelector(".invalid-feedback");
            if (fb && !ok && c.getAttribute("data-msg")) fb.textContent = c.getAttribute("data-msg");
        }
        campos.forEach(function (c) {
            c.addEventListener("blur", function () { if (c.value || c.dataset.tocado) { c.dataset.tocado = "1"; marcar(c); } });
            c.addEventListener("input", function () { if (c.dataset.tocado) marcar(c); });
        });
        form.addEventListener("submit", function (e) {
            if (!form.checkValidity()) {
                e.preventDefault();
                campos.forEach(function (c) { c.dataset.tocado = "1"; marcar(c); });
                var primero = form.querySelector(":invalid");
                if (primero) primero.focus();
                return;
            }
            var btn = form.querySelector("button[type=submit]");
            if (btn) btn.classList.add("cargando");
        });

        /* Progreso del registro */
        var barra = $("[data-progreso] span");
        if (barra) {
            var obligatorios = campos.filter(function (c) { return c.required; });
            var actualizar = function () {
                var ok = obligatorios.filter(function (c) { return c.value && c.checkValidity(); }).length;
                barra.style.width = Math.round(ok / obligatorios.length * 100) + "%";
            };
            campos.forEach(function (c) { c.addEventListener("input", actualizar); });
            actualizar();
        }
    });

    /* ---------- Diálogo de confirmación (reemplaza el confirm() del navegador) ---------- */
    var dialogo = $("#dialogoConfirmar");
    var formPendiente = null;
    if (dialogo && typeof dialogo.showModal === "function") {
        $$("form[data-confirmar]").forEach(function (f) {
            f.addEventListener("submit", function (e) {
                if (f.dataset.confirmado) return;
                e.preventDefault();
                formPendiente = f;
                $("#dialogoTexto").textContent = f.getAttribute("data-confirmar");
                dialogo.showModal();
            });
        });
        $("#dialogoSi").addEventListener("click", function () {
            dialogo.close();
            if (formPendiente) { formPendiente.dataset.confirmado = "1"; formPendiente.submit(); }
        });
        $("#dialogoNo").addEventListener("click", function () { dialogo.close(); formPendiente = null; });
    }

    /* ---------- Campo de tarjeta profesional solo para VETERINARIO ---------- */
    var rolSel = $("#idRol");
    var tarjeta = $("#bloqueTarjeta");
    if (rolSel && tarjeta) {
        var inputTp = tarjeta.querySelector("input");
        var revisarRol = function () {
            var esVet = (rolSel.options[rolSel.selectedIndex] || {}).text.trim() === "VETERINARIO";
            tarjeta.hidden = !esVet;
            inputTp.required = esVet;
        };
        rolSel.addEventListener("change", revisarRol);
        revisarRol();
    }

    /* ---------- Vista previa en vivo de la placa de la mascota ---------- */
    var previa = $("[data-previa]");
    if (previa) {
        var form = previa.closest("form") || document;
        var EMOJI = { PERRO: "🐶", GATO: "🐱", AVE: "🐦", ROEDOR: "🐹", OTRO: "🐾" };
        var pintar = function () {
            var v = function (n) { var c = form.querySelector('[name="' + n + '"]'); return c ? c.value.trim() : ""; };
            $("[data-p=nombre]", previa).textContent = v("nombre");
            $("[data-p=emoji]", previa).textContent = EMOJI[v("especie")] || "🐾";
            $("[data-p=raza]", previa).textContent = v("raza") || "Sin raza";
            var sexo = v("sexo");
            $("[data-p=sexo]", previa).textContent = sexo ? (sexo === "MACHO" ? "Macho" : "Hembra") : "—";
            $("[data-p=peso]", previa).textContent = v("pesoKg") ? v("pesoKg") + " kg" : "—";
            $("[data-p=edad]", previa).textContent = v("fechaNacimiento") ? edadTexto(v("fechaNacimiento")) : "Sin dato";
        };
        $$("input, select", form).forEach(function (c) { c.addEventListener("input", pintar); c.addEventListener("change", pintar); });
        pintar();
    }
    $$("[data-emoji]").forEach(function (el) {
        var E = { PERRO: "🐶", GATO: "🐱", AVE: "🐦", ROEDOR: "🐹", OTRO: "🐾" };
        el.textContent = E[el.getAttribute("data-emoji")] || "🐾";
    });

    /* ---------- Cuentas de prueba (solo rellenan el correo) ---------- */
    $$("[data-correo-demo]").forEach(function (b) {
        b.addEventListener("click", function () {
            var c = $("#correo"); c.value = b.getAttribute("data-correo-demo");
            var clave = $("#clave"); if (clave) clave.focus();
        });
    });

    /* ---------- Datos curiosos rotativos en el login ---------- */
    var curioso = $("[data-curiosos]");
    if (curioso) {
        var datos = [
            "Un gato duerme entre 12 y 16 horas al día. Por eso las citas en la mañana suelen ser más tranquilas.",
            "Los perros sudan sobre todo por las almohadillas de las patas.",
            "La vacuna antirrábica se refuerza cada año: PetSalud te avisa cuando se acerca la fecha.",
            "Los conejos y hámsteres tienen dientes que nunca dejan de crecer.",
            "Un perro adulto tiene 42 dientes; un gato adulto, 30."
        ];
        var i = 0, p = curioso.querySelector("p");
        p.textContent = datos[0];
        if (!reducirMovimiento) {
            setInterval(function () {
                p.style.opacity = 0;
                setTimeout(function () { i = (i + 1) % datos.length; p.textContent = datos[i]; p.style.opacity = 1; }, 400);
            }, 6500);
        }
    }

    /* ---------- Efecto de onda en los botones ---------- */
    if (!reducirMovimiento) {
        document.addEventListener("click", function (e) {
            var btn = e.target.closest(".btn");
            if (!btn) return;
            var r = btn.getBoundingClientRect(), s = Math.max(r.width, r.height);
            var o = document.createElement("span");
            o.className = "onda";
            o.style.width = o.style.height = s + "px";
            o.style.left = (e.clientX - r.left - s / 2) + "px";
            o.style.top = (e.clientY - r.top - s / 2) + "px";
            btn.appendChild(o);
            setTimeout(function () { o.remove(); }, 600);
        });
    }

    /* Tecla Escape cierra el menú móvil */
    document.addEventListener("keydown", function (e) { if (e.key === "Escape") document.body.classList.remove("menu-abierto"); });
})();

/* =========================================================================
   PetSalud · Capa cinematográfica de la landing (GSAP + ScrollTrigger + Lenis)
   - Portada: la foto crece de tarjeta a pantalla completa mientras haces scroll (pin + scrub)
   - Manifiesto: las palabras se iluminan una a una
   - Galería: scroll horizontal con parallax interno en cada foto
   - Cierre: la foto se expande al llegar
   Si GSAP no carga o la persona prefiere menos movimiento, se quita la clase
   "lp-js" y la página se ve completa y estática.
   ========================================================================= */
(function () {
    "use strict";
    var raiz = document.documentElement;
    var reducir = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    if (!window.gsap || !window.ScrollTrigger || reducir) { raiz.classList.remove("lp-js"); return; }

    var gsap = window.gsap, ScrollTrigger = window.ScrollTrigger;
    gsap.registerPlugin(ScrollTrigger);
    var $ = function (s, c) { return (c || document).querySelector(s); };
    var $$ = function (s, c) { return Array.prototype.slice.call((c || document).querySelectorAll(s)); };

    /* ---------- Scroll suave (Lenis), si cargó ---------- */
    var lenis = null;
    if (window.Lenis) {
        lenis = new window.Lenis({ duration: 1.15, smoothWheel: true });
        lenis.on("scroll", ScrollTrigger.update);
        gsap.ticker.add(function (t) { lenis.raf(t * 1000); });
        gsap.ticker.lagSmoothing(0);
        // Los enlaces internos (#equipo, #recorrido…) también se deslizan suavemente
        $$('a[href^="#"]').forEach(function (a) {
            a.addEventListener("click", function (e) {
                var id = a.getAttribute("href");
                var destino = id.length > 1 ? $(id) : null;
                if (!destino) return;
                e.preventDefault();
                lenis.scrollTo(destino, { offset: -72 });
            });
        });
    }

    var mm = gsap.matchMedia();

    /* ---------- 1. Intro de la portada (al cargar) ---------- */
    var intro = gsap.timeline({ defaults: { ease: "power4.out" }, delay: 0.1 });
    intro
        .to(".lp-cine-h1 .lp-linea > span", { y: 0, yPercent: 0, duration: 1.1, stagger: 0.14 })
        .to(".lp-cine .lp-in", { opacity: 1, y: 0, duration: 0.8, stagger: 0.1 }, "-=0.7")
        .from(".lp-cine-aparecer", { y: 90, opacity: 0, duration: 1.3 }, "-=1.0");
    // La propiedad inicial la dio el CSS (translateY 115%); GSAP la toma desde ahí
    gsap.set(".lp-cine-h1 .lp-linea > span", { yPercent: 115 });
    gsap.set(".lp-cine .lp-in", { y: 24 });

    /* ---------- 2. Portada: de tarjeta a pantalla completa ---------- */
    var cine = $(".lp-cine"), marco = $("[data-cine-marco]"), textos = $("[data-cine-textos]");
    var final = $("[data-cine-final]"), pista = $("[data-cine-pista]"), imgCine = $(".lp-cine-img");
    if (cine && marco) {
        var pinCine = $(".lp-cine-pin");
        // La tarjeta arranca justo debajo del texto, sin taparlo, en cualquier pantalla
        var cardTop = function () { return Math.round(textos.offsetTop + textos.offsetHeight + 24); };
        var cardBottom = function () { return Math.round(pinCine.clientHeight * 0.06); };
        var cardWidth = function () { return Math.round(Math.min(pinCine.clientWidth * (window.innerWidth < 576 ? 0.9 : 0.66), 940)); };
        gsap.set(marco, { xPercent: -50, left: "50%" });
        var tl = gsap.timeline({
            defaults: { ease: "none" },
            scrollTrigger: {
                trigger: cine, start: "top top", end: "+=170%", scrub: 0.8, pin: ".lp-cine-pin",
                anticipatePin: 1, invalidateOnRefresh: true,
                onUpdate: function (self) {
                    final.classList.toggle("activo", self.progress > 0.8);
                    pinCine.style.setProperty("--k", Math.max(0, 1 - self.progress * 2.4).toFixed(3));
                }
            }
        });
        tl.fromTo(marco,
            { top: cardTop, bottom: cardBottom, width: cardWidth, borderRadius: 28, rotationX: 10, rotationY: -9, transformPerspective: 1400 },
            { top: 0, bottom: 0, width: function () { return pinCine.clientWidth; }, borderRadius: 0, rotationX: 0, rotationY: 0, ease: "power2.inOut", duration: 1 }, 0)
          .fromTo(imgCine, { scale: 1.18 }, { scale: 1, duration: 1.2 }, 0)
          .to(textos, { y: -90, opacity: 0, duration: 0.4, ease: "power1.in" }, 0.02)
          .to(pista, { opacity: 0, duration: 0.12 }, 0)
          .to(".lp-esfera", { y: -120, opacity: 0, duration: 0.6, ease: "power1.in" }, 0)
          .fromTo(final, { opacity: 0, y: 44 }, { opacity: 1, y: 0, duration: 0.4, ease: "power2.out" }, 0.78);
        // Las mini-tarjetas salen disparadas hacia los lados mientras la foto se expande
        $$("[data-mini]").forEach(function (m) {
            var dir = parseFloat(m.getAttribute("data-dir")) || 1;
            tl.to(m, { x: function () { return dir * window.innerWidth * 0.34; }, y: -50, rotation: dir * 14, scale: 0.7, opacity: 0, duration: 0.55, ease: "power2.in" }, 0);
        });
    }

    /* ---------- 3. Manifiesto: palabras que se encienden ---------- */
    var manifiesto = $("[data-palabras]");
    if (manifiesto) {
        var texto = manifiesto.textContent.trim();
        manifiesto.setAttribute("aria-label", texto);
        manifiesto.textContent = "";
        texto.split(/\s+/).forEach(function (p, i, todas) {
            var s = document.createElement("span");
            s.className = "pal"; s.setAttribute("aria-hidden", "true");
            s.textContent = p + (i < todas.length - 1 ? " " : "");
            manifiesto.appendChild(s);
        });
        gsap.fromTo($$(".pal", manifiesto), { opacity: 0.14 }, {
            opacity: 1, ease: "none", stagger: 0.12,
            scrollTrigger: { trigger: manifiesto, start: "top 78%", end: "bottom 48%", scrub: true }
        });
    }

    /* ---------- 4. Placa: arranca su balanceo al verla ---------- */
    var colgante = $(".lp-colgante");
    if (colgante) ScrollTrigger.create({ trigger: colgante, start: "top 80%", once: true, onEnter: function () { colgante.classList.add("suena"); } });
    $$(".lp-escena").forEach(function (el) {
        gsap.fromTo(el, { y: 40 }, { y: -40, ease: "none", scrollTrigger: { trigger: el, start: "top bottom", end: "bottom top", scrub: true } });
    });

    /* ---------- 5. Galería horizontal con parallax (solo escritorio) ---------- */
    var galeria = $(".lp-galeria"), pistaG = $("[data-pista]"), barra = $("[data-galeria-progreso]");
    mm.add("(min-width: 992px)", function () {
        if (!galeria || !pistaG) return;
        var distancia = function () { return Math.max(0, pistaG.scrollWidth - window.innerWidth); };
        var mover = gsap.to(pistaG, {
            x: function () { return -distancia(); }, ease: "none",
            scrollTrigger: {
                trigger: galeria, start: "top top", end: function () { return "+=" + distancia(); },
                pin: ".lp-galeria-pin", scrub: 0.8, anticipatePin: 1, invalidateOnRefresh: true,
                onUpdate: function (self) { if (barra) gsap.set(barra, { scaleX: self.progress }); }
            }
        });
        $$(".lp-panel img", pistaG).forEach(function (img) {
            gsap.fromTo(img, { xPercent: -9 }, {
                xPercent: 9, ease: "none",
                scrollTrigger: { trigger: img.parentNode, containerAnimation: mover, start: "left right", end: "right left", scrub: true }
            });
        });
    });
    // En celular: las fotos se apilan y cada una se desplaza suavemente
    mm.add("(max-width: 991.98px)", function () {
        $$(".lp-panel img").forEach(function (img) {
            gsap.fromTo(img, { yPercent: -5 }, {
                yPercent: 5, ease: "none",
                scrollTrigger: { trigger: img.parentNode, start: "top bottom", end: "bottom top", scrub: true }
            });
        });
    });

    /* ---------- 6. Cierre: la foto se expande al llegar ---------- */
    var fin = $("[data-final]");
    if (fin) {
        var mf = $("[data-final-marco]", fin), cf = $("[data-final-contenido]", fin), imgf = $("img", mf);
        var tf = gsap.timeline({
            defaults: { ease: "none" },
            scrollTrigger: { trigger: fin, start: "top 92%", end: "top 8%", scrub: 0.8, invalidateOnRefresh: true }
        });
        tf.fromTo(mf, { clipPath: "inset(12% 16% 12% 16% round 36px)" }, { clipPath: "inset(0% 0% 0% 0% round 0px)", ease: "power2.inOut", duration: 1 }, 0)
          .fromTo(imgf, { scale: 1.3 }, { scale: 1, duration: 1 }, 0)
          .fromTo(cf, { opacity: 0, y: 40 }, { opacity: 1, y: 0, ease: "power2.out", duration: 0.45 }, 0.55);
    }

    /* ---------- Recalcular cuando cambia la altura de la página ----------
       (pestañas, recorrido, guía y preguntas frecuentes cambian de tamaño) */
    var pendiente = null;
    var refrescar = function () { clearTimeout(pendiente); pendiente = setTimeout(function () { ScrollTrigger.refresh(); }, 420); };
    $$(".lp-tabs, .lp-ruta, .lp-guia, .lp-faq").forEach(function (el) {
        el.addEventListener("click", refrescar);
        el.addEventListener("keyup", refrescar);
    });
    $$(".lp-faq details").forEach(function (d) { d.addEventListener("toggle", refrescar); });
    window.addEventListener("load", function () { ScrollTrigger.refresh(); });
})();

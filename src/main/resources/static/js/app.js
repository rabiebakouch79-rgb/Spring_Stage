(function () {
    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    if (!reduceMotion && window.Lenis) {
        const lenis = new Lenis({
            duration: 1.1,
            smoothWheel: true,
            wheelMultiplier: 0.9
        });

        function raf(time) {
            lenis.raf(time);
            window.requestAnimationFrame(raf);
        }
        window.requestAnimationFrame(raf);
    }

    if (!reduceMotion && window.gsap) {
        gsap.utils.toArray(".reveal-block").forEach((element) => {
            gsap.from(element, {
                opacity: 0,
                y: 18,
                duration: 0.65,
                ease: "power3.out",
                scrollTrigger: false
            });
        });
    }

    const sidebar = document.querySelector(".app-sidebar");
    const toggle = document.querySelector("[data-sidebar-toggle]");

    function setSidebarOpen(open) {
        document.body.classList.toggle("sidebar-open", open);
        if (toggle) {
            toggle.setAttribute("aria-expanded", String(open));
        }
    }

    if (sidebar && toggle) {
        toggle.addEventListener("click", function () {
            setSidebarOpen(!document.body.classList.contains("sidebar-open"));
        });
        document.querySelectorAll("[data-sidebar-close]").forEach(function (element) {
            element.addEventListener("click", function () {
                setSidebarOpen(false);
            });
        });
        document.addEventListener("keydown", function (event) {
            if (event.key === "Escape") {
                setSidebarOpen(false);
            }
        });
    }

    const currentPath = window.location.pathname.replace(/\/$/, "") || "/";
    let activeLink = null;
    let activeLength = -1;
    document.querySelectorAll("[data-sidebar-link][href]").forEach(function (link) {
        if (link.target === "_blank") {
            return;
        }
        const explicitMatch = link.getAttribute("data-sidebar-match");
        const linkPath = new URL(link.href, window.location.origin)
            .pathname.replace(/\/$/, "") || "/";
        let active;
        if (explicitMatch) {
            active = currentPath === explicitMatch
                || currentPath.indexOf(explicitMatch + "/") === 0;
        } else {
            active = linkPath === "/"
                ? currentPath === "/"
                : currentPath === linkPath || currentPath.indexOf(linkPath + "/") === 0;
        }
        if (active) {
            const score = (explicitMatch || linkPath).length;
            if (score > activeLength) {
                activeLink = link;
                activeLength = score;
            }
        }
    });
    if (activeLink) {
        activeLink.classList.add("is-active");
        activeLink.setAttribute("aria-current", "page");
    }

    document.querySelectorAll(".app-sidebar-link[href]").forEach(function (link) {
        link.addEventListener("click", function () {
            if (window.innerWidth < 992) {
                setSidebarOpen(false);
            }
        });
    });
})();

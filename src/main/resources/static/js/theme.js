(function () {
    "use strict";
    var KEY = "theme";
    var root = document.documentElement;
    var mql = window.matchMedia ? window.matchMedia("(prefers-color-scheme: dark)") : null;

    function systemTheme() {
        return mql && mql.matches ? "dark" : "light";
    }

    function storedTheme() {
        try { return localStorage.getItem(KEY); } catch (e) { return null; }
    }

    function apply(theme) {
        var t = theme === "dark" ? "dark" : "light";
        root.setAttribute("data-theme", t);
        root.setAttribute("data-bs-theme", t);
        var meta = document.querySelector('meta[name="theme-color"]');
        if (meta) meta.setAttribute("content", t === "dark" ? "#0b1220" : "#172554");
        var dark = t === "dark";
        document.querySelectorAll("[data-theme-toggle]").forEach(function (btn) {
            btn.setAttribute("aria-pressed", dark ? "true" : "false");
            btn.setAttribute("aria-label", dark ? "Activer le theme clair" : "Activer le theme sombre");
            btn.setAttribute("title", dark ? "Theme clair" : "Theme sombre");
        });
    }

    function current() {
        return root.getAttribute("data-theme") || storedTheme() || systemTheme();
    }

    function toggle() {
        var next = current() === "dark" ? "light" : "dark";
        try { localStorage.setItem(KEY, next); } catch (e) { /* stockage indisponible */ }
        apply(next);
    }

    function wire() {
        document.querySelectorAll("[data-theme-toggle]").forEach(function (btn) {
            if (btn.getAttribute("data-theme-wired")) return;
            btn.setAttribute("data-theme-wired", "1");
            btn.addEventListener("click", toggle);
        });
        apply(current());
    }

    if (!root.getAttribute("data-theme")) {
        apply(storedTheme() || systemTheme());
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", wire);
    } else {
        wire();
    }

    if (mql && mql.addEventListener) {
        mql.addEventListener("change", function (e) {
            if (!storedTheme()) apply(e.matches ? "dark" : "light");
        });
    }
})();

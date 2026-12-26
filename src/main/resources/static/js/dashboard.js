/*
 * Rendu des graphiques de tableau de bord (Chart.js).
 * Une page opt-in via <div data-dashboard="admin|enseignant|etudiant">.
 * Toutes les series proviennent de l'API REST /api/statistiques/* ;
 * aucune donnee n'est inventee. Les graphiques dont le canvas est absent
 * sont simplement ignores, ce qui permet de reutiliser ce script sur
 * plusieurs pages.
 */
(function () {
    "use strict";

    const hote = document.querySelector("[data-dashboard]");
    if (!hote || !window.Chart) {
        return;
    }

    const role = hote.getAttribute("data-dashboard");
    const reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const couleurs = {
        primaire: "#2563eb",
        navy: "#172554",
        bleu: "#3b82f6",
        succes: "#16a34a",
        warning: "#d97706",
        danger: "#dc2626",
        ardoise: "#64748b"
    };
    const base = {
        responsive: true,
        maintainAspectRatio: false,
        animation: reduce ? false : { duration: 650 }
    };
    const grille = { color: "#eef2f7" };

    function canvas(id) {
        return document.getElementById(id);
    }

    function afficherVide(id, estVide) {
        const c = canvas(id);
        const msg = document.querySelector('[data-empty-for="' + id + '"]');
        if (estVide) {
            if (c) { c.style.display = "none"; }
            if (msg) { msg.classList.remove("d-none"); }
            return false;
        }
        if (msg) { msg.classList.add("d-none"); }
        return true;
    }

    function somme(objet) {
        return Object.keys(objet || {}).reduce((total, cle) => total + Number(objet[cle] || 0), 0);
    }

    function ligneProgression(id, points) {
        if (!canvas(id) || !afficherVide(id, !points || points.length === 0)) {
            return;
        }
        new Chart(canvas(id), {
            type: "line",
            data: {
                labels: points.map(p => p.date),
                datasets: [{
                    label: "Avancement moyen declare (%)",
                    data: points.map(p => p.pourcentage),
                    borderColor: couleurs.primaire,
                    backgroundColor: "rgba(37,99,235,0.12)",
                    fill: true,
                    tension: 0.35,
                    pointRadius: 3,
                    pointBackgroundColor: couleurs.primaire
                }]
            },
            options: Object.assign({}, base, {
                plugins: { legend: { display: true, labels: { boxWidth: 12 } } },
                scales: {
                    x: { grid: { display: false } },
                    y: { beginAtZero: true, max: 100, grid: grille, ticks: { callback: v => v + "%" } }
                }
            })
        });
    }

    function diagrammeStatut(id, statut) {
        const labels = Object.keys(statut || {});
        const valeurs = labels.map(k => statut[k]);
        if (!canvas(id) || !afficherVide(id, somme(statut) === 0)) {
            return;
        }
        new Chart(canvas(id), {
            type: "doughnut",
            data: {
                labels: labels,
                datasets: [{
                    data: valeurs,
                    backgroundColor: [couleurs.warning, couleurs.bleu, couleurs.ardoise, couleurs.succes],
                    borderWidth: 0
                }]
            },
            options: Object.assign({}, base, {
                cutout: "62%",
                plugins: { legend: { position: "bottom", labels: { boxWidth: 12 } } }
            })
        });
    }

    function barresAvancement(id, tranches) {
        const labels = Object.keys(tranches || {});
        const valeurs = labels.map(k => tranches[k]);
        if (!canvas(id) || !afficherVide(id, valeurs.reduce((a, b) => a + b, 0) === 0)) {
            return;
        }
        new Chart(canvas(id), {
            type: "bar",
            data: {
                labels: labels,
                datasets: [{
                    label: "Stages", data: valeurs,
                    backgroundColor: couleurs.bleu, borderRadius: 6, maxBarThickness: 46
                }]
            },
            options: Object.assign({}, base, {
                plugins: { legend: { display: false } },
                scales: {
                    x: { grid: { display: false } },
                    y: { beginAtZero: true, ticks: { precision: 0 }, grid: grille }
                }
            })
        });
    }

    function barresHorizontales(id, lignes, cleLabel, cleValeur, couleur, libelle) {
        if (!canvas(id) || !afficherVide(id, !lignes || lignes.length === 0)) {
            return;
        }
        new Chart(canvas(id), {
            type: "bar",
            data: {
                labels: lignes.map(l => l[cleLabel]),
                datasets: [{
                    label: libelle, data: lignes.map(l => l[cleValeur]),
                    backgroundColor: couleur, borderRadius: 6, maxBarThickness: 26
                }]
            },
            options: Object.assign({}, base, {
                indexAxis: "y",
                plugins: { legend: { display: false } },
                scales: {
                    x: { beginAtZero: true, ticks: { precision: 0 }, grid: grille },
                    y: { grid: { display: false } }
                }
            })
        });
    }

    function barresVerticales(id, lignes, cleLabel, cleValeur, couleur, libelle) {
        if (!canvas(id) || !afficherVide(id, !lignes || lignes.length === 0)) {
            return;
        }
        new Chart(canvas(id), {
            type: "bar",
            data: {
                labels: lignes.map(l => l[cleLabel]),
                datasets: [{
                    label: libelle, data: lignes.map(l => l[cleValeur]),
                    backgroundColor: couleur, borderRadius: 6, maxBarThickness: 34
                }]
            },
            options: Object.assign({}, base, {
                plugins: { legend: { display: false } },
                scales: {
                    x: { grid: { display: false }, ticks: { maxRotation: 0, autoSkip: true } },
                    y: { beginAtZero: true, ticks: { precision: 0 }, grid: grille }
                }
            })
        });
    }

    function echec() {
        document.querySelectorAll("canvas[id^='chart']").forEach(function (c) {
            afficherVide(c.id, true);
        });
    }

    if (role === "admin" || role === "enseignant") {
        const url = role === "admin" ? "/api/statistiques" : "/api/statistiques/enseignant";
        fetch(url, { headers: { "Accept": "application/json" }, credentials: "same-origin" })
            .then(function (r) {
                if (!r.ok) { throw new Error("HTTP " + r.status); }
                return r.json();
            })
            .then(function (data) {
                diagrammeStatut("chartStatut", data.stagesParStatut);
                barresAvancement("chartAvancement", data.avancementParTranche);
                ligneProgression("chartProgression", data.progressionDansLeTemps);
                if (role === "admin") {
                    barresHorizontales("chartEntreprise", data.stagesParEntreprise,
                        "entreprise", "nombre", couleurs.navy, "Stages");
                    barresVerticales("chartCharge", data.chargeEnseignants,
                        "enseignant", "nombreEtudiants", couleurs.succes, "Etudiants encadres");
                } else {
                    barresVerticales("chartCharge", data.etudiants,
                        "nom", "avancement", couleurs.succes, "Avancement (%)");
                }
            })
            .catch(echec);
    } else if (role === "etudiant") {
        fetch("/api/statistiques/etudiant", { headers: { "Accept": "application/json" }, credentials: "same-origin" })
            .then(function (r) {
                if (!r.ok) { throw new Error("HTTP " + r.status); }
                return r.json();
            })
            .then(function (data) {
                ligneProgression("chartHistorique", data.historiqueAvancement);
            })
            .catch(echec);
    }
})();

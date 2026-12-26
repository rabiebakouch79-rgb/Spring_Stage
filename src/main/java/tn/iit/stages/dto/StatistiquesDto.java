package tn.iit.stages.dto;

import java.util.List;
import java.util.Map;

/**
 * Indicateurs du tableau de bord administrateur (SSR) et de l'API REST
 * ({@code GET /api/statistiques}, {@code GET /api/statistiques/admin}).
 *
 * <p>Les champs historiques ({@code totalEtudiants} ... {@code stagesParEntreprise})
 * restent inchanges pour ne pas casser l'interface CSR. Les champs ajoutes
 * exposent les indicateurs des nouveaux tableaux de bord analytiques.</p>
 *
 * <p>Chaque indicateur est calcule a partir de la base (requetes de comptage
 * et d'agregation) ; aucune donnee n'est inventee.</p>
 */
public record StatistiquesDto(
        long totalEtudiants,
        long totalEnseignants,
        long totalEntreprises,
        long totalStages,
        long etudiantsSansEncadrant,
        long totalEtapes,
        long etapesValidees,
        Map<String, Long> stagesParStatut,
        List<StageParEntreprise> stagesParEntreprise,

        /* ---- Indicateurs enrichis (tableau de bord analytique) ---- */
        long stagesEnCours,
        long stagesTermines,
        long stagesValides,
        long stagesEnAttente,
        long etudiantsSansStage,
        double tauxValidationEtapes,
        List<ChargeEnseignant> chargeEnseignants,
        Map<String, Long> avancementParTranche,
        List<EtudiantAttention> etudiantsEnAttention,
        List<PointProgression> progressionDansLeTemps) {

    public record StageParEntreprise(String entreprise, long nombre) {
    }

    /** Nombre d'etudiants encadres par enseignant (charge de supervision). */
    public record ChargeEnseignant(String enseignant, long nombreEtudiants) {
    }

    /** Etudiant necessitant une attention (sans encadrant, sans stage, retard...). */
    public record EtudiantAttention(Long id, String nom, String raison) {
    }

    /** Point d'une serie temporelle d'avancement (date ISO + pourcentage moyen). */
    public record PointProgression(String date, double pourcentage) {
    }
}

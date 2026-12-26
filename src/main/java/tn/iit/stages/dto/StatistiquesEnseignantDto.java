package tn.iit.stages.dto;

import java.util.List;
import java.util.Map;

/**
 * Statistiques de supervision, strictement limitees aux etudiants affectes a
 * l'enseignant encadrant concerne. Calculees a partir de la base.
 */
public record StatistiquesEnseignantDto(
        Long enseignantId,
        String enseignantNom,
        long totalEtudiants,
        long stagesEnCours,
        long stagesTermines,
        long etudiantsSansStage,
        long etapesAValider,
        long reunionsTotal,
        double avancementMoyen,
        Map<String, Long> stagesParStatut,
        Map<String, Long> avancementParTranche,
        List<StatistiquesDto.PointProgression> progressionDansLeTemps,
        List<StatistiquesDto.EtudiantAttention> etudiantsEnAttention,
        List<EtudiantSuivi> etudiants) {

    /** Ligne de suivi d'un etudiant encadre. */
    public record EtudiantSuivi(
            Long id,
            String nom,
            String filiere,
            String niveau,
            boolean aUnStage,
            String sujetStage,
            String entreprise,
            String statutStage,
            int avancement,
            Integer dernierAvancementDeclare) {
    }
}

package tn.iit.stages.dto;

import java.util.List;

/**
 * Statistiques de l'espace etudiant : uniquement les donnees de l'etudiant
 * connecte (aucune fuite vers les autres etudiants). Calculees a partir de la
 * base ; l'historique d'avancement provient des declarations reelles.
 */
public record StatistiquesEtudiantDto(
        Long etudiantId,
        String etudiantNom,
        boolean aUnStage,
        Long stageId,
        String sujet,
        String entreprise,
        String statut,
        String dateDebut,
        String dateFin,
        int avancementEtapes,
        Integer dernierAvancementDeclare,
        String encadrantNom,
        long reunions,
        long livrables,
        long observations,
        long etapesTotal,
        long etapesValidees,
        List<StatistiquesDto.PointProgression> historiqueAvancement,
        List<EtapeInfo> etapes,
        List<ReunionInfo> reunionsListe,
        List<ObservationInfo> observationsListe) {

    public record EtapeInfo(String titre, int ordre, String statut, String dateValidation) {
    }

    public record ReunionInfo(String date, String heure, String objet, String compteRendu,
                              String lieu, String lienVisio, String statut) {
    }

    public record ObservationInfo(String date, String type, String contenu, String auteur) {
    }
}

package tn.iit.stages.service;

import tn.iit.stages.model.Stage;
import tn.iit.stages.model.StatutStage;

import java.util.List;
import java.util.Optional;

public interface StageService {

    List<Stage> findAll();

    List<Stage> rechercher(String sujet);

    List<Stage> findByStatut(StatutStage statut);

    List<Stage> findByEntreprise(Long entrepriseId);

    /**
     * Liste filtrable respectant le perimetre : si {@code enseignantId} est non
     * nul, seuls les stages des etudiants encadres par cet enseignant sont
     * retournes (null = tous les stages, reserve a l'administrateur).
     */
    List<Stage> lister(Long enseignantId, StatutStage statut, String sujet);

    Optional<Stage> findById(Long id);

    Stage getById(Long id);

    Stage create(Stage stage, Long entrepriseId, Long etudiantId);

    Stage update(Long id, Stage stage, Long entrepriseId, Long etudiantId);

    void delete(Long id);
}

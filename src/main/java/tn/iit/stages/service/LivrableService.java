package tn.iit.stages.service;

import tn.iit.stages.model.Livrable;
import tn.iit.stages.model.StatutLivrable;

import java.util.List;

public interface LivrableService {

    List<Livrable> findByStage(Long stageId);

    Livrable getById(Long id);

    Livrable add(Long stageId, Livrable livrable);

    /**
     * Enregistre une decision de revue sur un livrable : statut, relecteur (enseignant),
     * date de revue et commentaire. Le perimetre (etudiant encadre par l'enseignant)
     * est verifie par l'appelant (controleur).
     */
    Livrable changerStatut(Long livrableId, StatutLivrable statut, Long enseignantId, String feedback);

    void delete(Long id);
}

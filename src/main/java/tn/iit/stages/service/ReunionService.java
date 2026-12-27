package tn.iit.stages.service;

import tn.iit.stages.model.Reunion;

import java.util.List;

public interface ReunionService {

    List<Reunion> findByStage(Long stageId);

    /** Reunions de tous les etudiants encadres par un enseignant. */
    List<Reunion> findByEncadrant(Long enseignantId);

    Reunion getById(Long id);

    Reunion add(Long stageId, Reunion reunion);

    Reunion update(Long id, Reunion donnees);

    /** Annule une reunion (statut ANNULEE). */
    Reunion annuler(Long id);

    /** Marque une reunion comme realisee. */
    Reunion marquerRealisee(Long id);

    void delete(Long id);
}

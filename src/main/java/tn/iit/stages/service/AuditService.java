package tn.iit.stages.service;

import tn.iit.stages.model.AuditEvent;

import java.util.List;

/**
 * Journal d'audit applicatif (append-only). Aucun endpoint de modification ou
 * de suppression n'est expose : les evenements sont crees par les operations
 * metier et consultes en lecture seule par l'administrateur.
 */
public interface AuditService {

    /** Enregistre un evenement en resolvant l'auteur depuis la session courante. */
    void enregistrer(String action, String entite, Long entiteId, String description);

    /** Derniers evenements (ordre chronologique inverse, limite raisonnable). */
    List<AuditEvent> derniers();
}

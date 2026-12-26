package tn.iit.stages.service;

import tn.iit.stages.dto.StatistiquesDto;
import tn.iit.stages.dto.StatistiquesEnseignantDto;
import tn.iit.stages.dto.StatistiquesEtudiantDto;

/**
 * Calcul des indicateurs et series analytiques par role. Toutes les valeurs
 * proviennent de la base (comptages / agregations) ; aucune donnee n'est
 * fabriquee. Les vues enseignant et etudiant sont strictement limitees au
 * perimetre de l'utilisateur concerne.
 */
public interface StatistiquesService {

    /** Vue globale (administrateur). */
    StatistiquesDto admin();

    /** Vue d'un enseignant : uniquement ses etudiants affectes. */
    StatistiquesEnseignantDto enseignant(Long enseignantId);

    /** Vue d'un etudiant : uniquement ses propres donnees. */
    StatistiquesEtudiantDto etudiant(Long etudiantId);
}

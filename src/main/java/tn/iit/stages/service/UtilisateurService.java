package tn.iit.stages.service;

import tn.iit.stages.dto.InscriptionForm;
import tn.iit.stages.model.Utilisateur;

import java.util.Optional;

public interface UtilisateurService {

    Optional<Utilisateur> findByEmail(String email);

    /**
     * Cree un compte (ETUDIANT ou ENSEIGNANT) et la fiche metier associee.
     *
     * @throws tn.iit.stages.exception.BusinessException si l'email ou le
     *         numero etudiant est deja utilise, ou si le role est invalide.
     */
    Utilisateur inscrire(InscriptionForm form);
}

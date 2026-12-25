package tn.iit.stages.config;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Utilisateur;
import tn.iit.stages.repository.UtilisateurRepository;

import java.util.Optional;

/**
 * Acces au compte connecte : identite (email), fiche liee (etudiant ou
 * enseignant) et controle de propriete des espaces.
 */
@Component
public class CurrentUserService {

    private final UtilisateurRepository utilisateurRepository;

    public CurrentUserService(UtilisateurRepository utilisateurRepository) {
        this.utilisateurRepository = utilisateurRepository;
    }

    public boolean estAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    public Optional<Utilisateur> utilisateurCourant() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()
                || auth instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return utilisateurRepository.findByEmail(auth.getName().trim().toLowerCase());
    }

    public Utilisateur requireUtilisateur() {
        return utilisateurCourant()
                .orElseThrow(() -> new AccessDeniedException(
                        "Aucun compte utilisateur n'est associe a cette session."));
    }

    public Long etudiantId() {
        return utilisateurCourant()
                .map(Utilisateur::getEtudiant)
                .map(Etudiant::getId)
                .orElse(null);
    }

    public Long enseignantId() {
        return utilisateurCourant()
                .map(Utilisateur::getEnseignant)
                .map(Enseignant::getId)
                .orElse(null);
    }

    /**
     * Un administrateur peut consulter n'importe quel espace etudiant ; un
     * etudiant ne peut acceder qu'a son propre espace.
     */
    public void verifierAccesEtudiant(Long etudiantId) {
        if (estAdmin()) {
            return;
        }
        Long courant = etudiantId();
        if (courant == null || !courant.equals(etudiantId)) {
            throw new AccessDeniedException(
                    "Acces interdit : cet espace etudiant ne vous appartient pas.");
        }
    }
}

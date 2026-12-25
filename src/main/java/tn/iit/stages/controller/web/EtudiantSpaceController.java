package tn.iit.stages.controller.web;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import tn.iit.stages.config.CurrentUserService;

/**
 * Espace "etudiant stagiaire" : redirige le compte connecte vers sa propre
 * fiche (/etudiants/{id}). Les autres fiches sont inaccessibles.
 */
@Controller
@RequestMapping("/etudiant")
public class EtudiantSpaceController {

    private final CurrentUserService currentUserService;

    public EtudiantSpaceController(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    @GetMapping("/espace")
    public String monEspace() {
        Long id = currentUserService.etudiantId();
        if (id == null) {
            throw new AccessDeniedException(
                    "Aucune fiche etudiante n'est associee a ce compte.");
        }
        return "redirect:/etudiants/" + id;
    }
}

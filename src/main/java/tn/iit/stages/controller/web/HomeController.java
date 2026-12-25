package tn.iit.stages.controller.web;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import tn.iit.stages.service.StageService;

/**
 * Page d'accueil publique. Un utilisateur deja connecte est redirige vers son
 * espace personnel (tableau de bord admin, espace enseignant ou fiche
 * etudiant) : la page publique ne propose donc jamais de "choisir un role".
 */
@Controller
public class HomeController {

    private final StageService stageService;

    public HomeController(StageService stageService) {
        this.stageService = stageService;
    }

    @GetMapping("/")
    public String accueil(Authentication authentication) {
        if (estConnecte(authentication)) {
            return "redirect:" + espaceDe(authentication);
        }
        return "accueil";
    }

    /** Espace administrateur : tableau de bord et statistiques. */
    @GetMapping("/admin")
    public String tableauDeBord(Model model) {
        model.addAttribute("stats", stageService.statistiques());
        model.addAttribute("stages", stageService.findAll());
        return "index";
    }

    private boolean estConnecte(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    private String espaceDe(Authentication authentication) {
        if (aRole(authentication, "ROLE_ADMIN")) {
            return "/admin";
        }
        if (aRole(authentication, "ROLE_ENSEIGNANT")) {
            return "/enseignant/espace";
        }
        return "/etudiant/espace";
    }

    private boolean aRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> role.equals(a.getAuthority()));
    }
}

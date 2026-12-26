package tn.iit.stages.controller.web;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import tn.iit.stages.config.CurrentUserService;
import tn.iit.stages.dto.StatistiquesEtudiantDto;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.StatistiquesService;

/**
 * Espace "etudiant stagiaire" : tableau de bord, informations de stage,
 * suivi de l'avancement, livrables, reunions, observations et profil.
 * Toutes les pages sont limitees a l'etudiant connecte (aucune fuite vers
 * les autres etudiants).
 */
@Controller
@RequestMapping("/etudiant")
public class EtudiantSpaceController {

    private final CurrentUserService currentUserService;
    private final StatistiquesService statistiquesService;
    private final EtudiantService etudiantService;

    public EtudiantSpaceController(CurrentUserService currentUserService,
                                   StatistiquesService statistiquesService,
                                   EtudiantService etudiantService) {
        this.currentUserService = currentUserService;
        this.statistiquesService = statistiquesService;
        this.etudiantService = etudiantService;
    }

    @GetMapping("/espace")
    public String monEspace(Model model) {
        return charger(model, "etudiants/espace");
    }

    @GetMapping("/stage")
    public String monStage(Model model) {
        return charger(model, "etudiants/stage");
    }

    @GetMapping("/avancement")
    public String monAvancement(Model model) {
        return charger(model, "etudiants/avancement");
    }

    @GetMapping("/livrables")
    public String mesLivrables(Model model) {
        return charger(model, "etudiants/livrables");
    }

    @GetMapping("/reunions")
    public String mesReunions(Model model) {
        return charger(model, "etudiants/reunions");
    }

    @GetMapping("/observations")
    public String mesObservations(Model model) {
        return charger(model, "etudiants/observations");
    }

    @GetMapping("/profil")
    public String monProfil(Model model) {
        return charger(model, "etudiants/profil");
    }

    private String charger(Model model, String vue) {
        Long id = currentUserService.etudiantId();
        if (id == null) {
            throw new AccessDeniedException(
                    "Aucune fiche etudiante n'est associee a ce compte.");
        }
        StatistiquesEtudiantDto stats = statistiquesService.etudiant(id);
        model.addAttribute("stats", stats);
        model.addAttribute("etudiant", etudiantService.getById(id));
        return vue;
    }
}

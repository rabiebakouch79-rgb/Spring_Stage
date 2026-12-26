package tn.iit.stages.controller.web;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import tn.iit.stages.config.CurrentUserService;
import tn.iit.stages.dto.StatistiquesEnseignantDto;
import tn.iit.stages.model.EtapeProgression;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.StatutEtape;
import tn.iit.stages.model.Stage;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.StatistiquesService;

import java.util.ArrayList;
import java.util.List;

/**
 * Espace "enseignant encadrant" : tableau de bord des etudiants affectes,
 * analyse de supervision et actions de suivi. L'enseignant connecte voit
 * uniquement son espace ; l'administrateur peut consulter n'importe quel
 * enseignant. Toutes les statistiques sont calculees sur le seul perimetre de
 * l'enseignant concerne.
 */
@Controller
@RequestMapping("/enseignant")
public class EnseignantSpaceController {

    private final EnseignantService enseignantService;
    private final EtudiantService etudiantService;
    private final StatistiquesService statistiquesService;
    private final CurrentUserService currentUserService;

    public EnseignantSpaceController(EnseignantService enseignantService,
                                     EtudiantService etudiantService,
                                     StatistiquesService statistiquesService,
                                     CurrentUserService currentUserService) {
        this.enseignantService = enseignantService;
        this.etudiantService = etudiantService;
        this.statistiquesService = statistiquesService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/espace")
    public String monEspace(Model model) {
        Long id = currentUserService.enseignantId();
        if (id == null) {
            throw new AccessDeniedException(
                    "Aucune fiche enseignant n'est associee a ce compte.");
        }
        return construireEspace(id, model, "enseignants/espace");
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}")
    public String espace(@PathVariable Long id, Model model) {
        return construireEspace(id, model, "enseignants/espace");
    }

    /** Analyse de supervision (perimetre de l'enseignant connecte). */
    @GetMapping("/analytics")
    public String analytics(Model model) {
        Long id = currentUserService.enseignantId();
        if (id == null) {
            throw new AccessDeniedException(
                    "Aucune fiche enseignant n'est associee a ce compte.");
        }
        return construireEspace(id, model, "enseignants/analytics");
    }

    private String construireEspace(Long id, Model model, String vue) {
        StatistiquesEnseignantDto stats = statistiquesService.enseignant(id);
        List<Etudiant> etudiants = etudiantService.findByEncadrant(id);
        List<EtapeProgression> etapesAValider = etapesAValider(etudiants);

        model.addAttribute("enseignant", enseignantService.getById(id));
        model.addAttribute("stats", stats);
        model.addAttribute("etudiants", etudiants);
        model.addAttribute("etapesAValider", etapesAValider);

        // Attributs historiques conserves pour la compatibilite des vues.
        model.addAttribute("nbEtudiants", stats.totalEtudiants());
        model.addAttribute("nbSansStage", stats.etudiantsSansStage());
        model.addAttribute("nbStagesEnCours", stats.stagesEnCours());
        model.addAttribute("nbReunions", stats.reunionsTotal());
        return vue;
    }

    private List<EtapeProgression> etapesAValider(List<Etudiant> etudiants) {
        List<EtapeProgression> etapes = new ArrayList<>();
        for (Etudiant etudiant : etudiants) {
            Stage stage = etudiant.getStage();
            if (stage == null) {
                continue;
            }
            for (EtapeProgression etape : stage.getEtapes()) {
                if (etape.getStatut() != StatutEtape.VALIDEE) {
                    etapes.add(etape);
                }
            }
        }
        return etapes;
    }
}

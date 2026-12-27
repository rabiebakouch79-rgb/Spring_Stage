package tn.iit.stages.controller.web;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import tn.iit.stages.config.CurrentUserService;
import tn.iit.stages.model.EtapeProgression;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Livrable;
import tn.iit.stages.model.StatutEtape;
import tn.iit.stages.model.StatutLivrable;
import tn.iit.stages.model.Stage;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.EtudiantService;

import java.util.ArrayList;
import java.util.List;

/**
 * Centre de validation de l'enseignant : etapes de progression en attente et
 * livrables a revoir, limites aux etudiants encadres par l'enseignant connecte.
 * Les decisions sont enregistrees via les endpoints de suivi du stage
 * (/{@code /stages/{id}/etapes/{eid}/valider} et .../livrables/{lid}/review).
 */
@Controller
@RequestMapping("/enseignant")
public class EnseignantValidationController {

    private final EtudiantService etudiantService;
    private final EnseignantService enseignantService;
    private final CurrentUserService currentUserService;

    public EnseignantValidationController(EtudiantService etudiantService,
                                          EnseignantService enseignantService,
                                          CurrentUserService currentUserService) {
        this.etudiantService = etudiantService;
        this.enseignantService = enseignantService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/validations")
    public String validations(Model model) {
        Long enseignantId = currentUserService.enseignantId();
        if (enseignantId == null) {
            throw new AccessDeniedException(
                    "Aucune fiche enseignant n'est associee a ce compte.");
        }

        List<EtapeProgression> etapesAValider = new ArrayList<>();
        List<EtapeProgression> etapesValidees = new ArrayList<>();
        List<Livrable> livrablesARevoir = new ArrayList<>();
        List<Livrable> livrablesApprouves = new ArrayList<>();

        for (Etudiant etudiant : etudiantService.findByEncadrant(enseignantId)) {
            Stage stage = etudiant.getStage();
            if (stage == null) {
                continue;
            }
            for (EtapeProgression etape : stage.getEtapes()) {
                if (etape.getStatut() == StatutEtape.VALIDEE) {
                    etapesValidees.add(etape);
                } else {
                    etapesAValider.add(etape);
                }
            }
            for (Livrable livrable : stage.getLivrables()) {
                if (livrable.getStatut() == StatutLivrable.APPROUVE) {
                    livrablesApprouves.add(livrable);
                } else {
                    // null (lignes historiques) est traite comme "a revoir"
                    livrablesARevoir.add(livrable);
                }
            }
        }

        model.addAttribute("enseignant", enseignantService.getById(enseignantId));
        model.addAttribute("etapesAValider", etapesAValider);
        model.addAttribute("etapesValidees", etapesValidees);
        model.addAttribute("livrablesARevoir", livrablesARevoir);
        model.addAttribute("livrablesApprouves", livrablesApprouves);
        return "enseignants/validations";
    }
}

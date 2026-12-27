package tn.iit.stages.controller.web;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.config.CurrentUserService;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.Stage;
import tn.iit.stages.service.AuditService;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.NotificationService;
import tn.iit.stages.service.ReunionService;
import tn.iit.stages.service.StageService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Gestion des reunions de suivi par l'enseignant connecte : planification,
 * replanification, annulation et marquage comme realisee. Toutes les operations
 * verifient que le stage/reunion appartient a un etudiant de l'enseignant.
 */
@Controller
@RequestMapping("/enseignant/reunions")
public class EnseignantReunionController {

    private final ReunionService reunionService;
    private final EtudiantService etudiantService;
    private final EnseignantService enseignantService;
    private final StageService stageService;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public EnseignantReunionController(ReunionService reunionService,
                                       EtudiantService etudiantService,
                                       EnseignantService enseignantService,
                                       StageService stageService,
                                       CurrentUserService currentUserService,
                                       AuditService auditService,
                                       NotificationService notificationService) {
        this.reunionService = reunionService;
        this.etudiantService = etudiantService;
        this.enseignantService = enseignantService;
        this.stageService = stageService;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @GetMapping
    public String lister(Model model) {
        Long enseignantId = requireEnseignant();
        List<Etudiant> avecStage = etudiantService.findByEncadrant(enseignantId).stream()
                .filter(e -> e.getStage() != null)
                .toList();
        model.addAttribute("enseignant", enseignantService.getById(enseignantId));
        model.addAttribute("etudiantsAvecStage", avecStage);
        model.addAttribute("reunions", reunionService.findByEncadrant(enseignantId));
        return "enseignants/reunions";
    }

    @PostMapping
    public String planifier(@RequestParam Long stageId,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateReunion,
                            @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime heure,
                            @RequestParam String objet,
                            @RequestParam(required = false) String lieu,
                            @RequestParam(required = false) String lienVisio,
                            @RequestParam(required = false) String compteRendu,
                            RedirectAttributes redirectAttributes) {
        Long enseignantId = requireEnseignant();
        verifierProprietaireStage(stageId, enseignantId);

        Reunion reunion = new Reunion(dateReunion, objet, compteRendu);
        reunion.setHeure(heure);
        reunion.setLieu(lieu);
        reunion.setLienVisio(lienVisio);
        reunionService.add(stageId, reunion);
        auditService.enregistrer("REUNION", "Stage", stageId, "Reunion planifiee: " + objet);
        Stage stage = stageService.getById(stageId);
        if (stage.getEtudiant() != null) {
            notificationService.notifierEtudiant(stage.getEtudiant().getId(), "REUNION",
                    "Reunion planifiee", objet + " le " + dateReunion + ".",
                    "/etudiant/reunions");
        }
        redirectAttributes.addFlashAttribute("message", "Reunion planifiee.");
        return "redirect:/enseignant/reunions";
    }

    @PostMapping("/{reunionId}/update")
    public String replanifier(@PathVariable Long reunionId,
                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateReunion,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime heure,
                              @RequestParam String objet,
                              @RequestParam(required = false) String lieu,
                              @RequestParam(required = false) String lienVisio,
                              @RequestParam(required = false) String compteRendu,
                              RedirectAttributes redirectAttributes) {
        Long enseignantId = requireEnseignant();
        verifierProprietaireReunion(reunionId, enseignantId);

        Reunion donnees = new Reunion(dateReunion, objet, compteRendu);
        donnees.setHeure(heure);
        donnees.setLieu(lieu);
        donnees.setLienVisio(lienVisio);
        reunionService.update(reunionId, donnees);
        auditService.enregistrer("REUNION", "Reunion", reunionId, "Reunion replanifiee");
        notifierEtudiantDeReunion(reunionId, "Reunion modifiee",
                "Une reunion a ete replanifiee.");
        redirectAttributes.addFlashAttribute("message", "Reunion mise a jour.");
        return "redirect:/enseignant/reunions";
    }

    @PostMapping("/{reunionId}/cancel")
    public String annuler(@PathVariable Long reunionId, RedirectAttributes redirectAttributes) {
        Long enseignantId = requireEnseignant();
        verifierProprietaireReunion(reunionId, enseignantId);
        reunionService.annuler(reunionId);
        auditService.enregistrer("REUNION", "Reunion", reunionId, "Reunion annulee");
        notifierEtudiantDeReunion(reunionId, "Reunion annulee",
                "Une reunion de suivi a ete annulee.");
        redirectAttributes.addFlashAttribute("message", "Reunion annulee.");
        return "redirect:/enseignant/reunions";
    }

    @PostMapping("/{reunionId}/realisee")
    public String realiser(@PathVariable Long reunionId, RedirectAttributes redirectAttributes) {
        Long enseignantId = requireEnseignant();
        verifierProprietaireReunion(reunionId, enseignantId);
        reunionService.marquerRealisee(reunionId);
        auditService.enregistrer("REUNION", "Reunion", reunionId, "Reunion marquee realisee");
        redirectAttributes.addFlashAttribute("message", "Reunion marquee comme realisee.");
        return "redirect:/enseignant/reunions";
    }

    /* --------------------------- helpers --------------------------- */

    private void notifierEtudiantDeReunion(Long reunionId, String titre, String message) {
        Reunion reunion = reunionService.getById(reunionId);
        Stage stage = reunion.getStage();
        if (stage != null && stage.getEtudiant() != null) {
            notificationService.notifierEtudiant(stage.getEtudiant().getId(), "REUNION",
                    titre, message, "/etudiant/reunions");
        }
    }

    private Long requireEnseignant() {
        Long id = currentUserService.enseignantId();
        if (id == null) {
            throw new AccessDeniedException(
                    "Aucune fiche enseignant n'est associee a ce compte.");
        }
        return id;
    }

    private void verifierProprietaireStage(Long stageId, Long enseignantId) {
        Stage stage = stageService.getById(stageId);
        Long proprietaire = stage.getEtudiant() != null && stage.getEtudiant().getEncadrant() != null
                ? stage.getEtudiant().getEncadrant().getId() : null;
        if (!enseignantId.equals(proprietaire)) {
            throw new AccessDeniedException("Ce stage ne fait pas partie de vos etudiants.");
        }
    }

    private void verifierProprietaireReunion(Long reunionId, Long enseignantId) {
        Reunion reunion = reunionService.getById(reunionId);
        Stage stage = reunion.getStage();
        Long proprietaire = stage != null && stage.getEtudiant() != null
                && stage.getEtudiant().getEncadrant() != null
                ? stage.getEtudiant().getEncadrant().getId() : null;
        if (!enseignantId.equals(proprietaire)) {
            throw new AccessDeniedException("Cette reunion ne fait pas partie de vos etudiants.");
        }
    }
}

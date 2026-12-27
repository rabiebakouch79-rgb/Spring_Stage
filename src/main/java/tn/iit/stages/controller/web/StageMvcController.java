package tn.iit.stages.controller.web;

import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.config.CurrentUserService;
import tn.iit.stages.exception.BusinessException;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.EtapeProgression;
import tn.iit.stages.model.Livrable;
import tn.iit.stages.model.Observation;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.StatutStage;
import tn.iit.stages.model.StatutLivrable;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.TypeObservation;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.EntrepriseService;
import tn.iit.stages.service.AuditService;
import tn.iit.stages.service.EtapeProgressionService;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.LivrableService;
import tn.iit.stages.service.NotificationService;
import tn.iit.stages.service.ObservationService;
import tn.iit.stages.service.ReunionService;
import tn.iit.stages.service.StageService;

/**
 * Interface SSR (Thymeleaf) de gestion des stages et de leur suivi :
 * reunions, observations, etapes de progression et livrables.
 */
@Controller
@RequestMapping("/stages")
public class StageMvcController {

    private final StageService stageService;
    private final EntrepriseService entrepriseService;
    private final EtudiantService etudiantService;
    private final EnseignantService enseignantService;
    private final ReunionService reunionService;
    private final ObservationService observationService;
    private final EtapeProgressionService etapeService;
    private final LivrableService livrableService;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public StageMvcController(StageService stageService,
                              EntrepriseService entrepriseService,
                              EtudiantService etudiantService,
                              EnseignantService enseignantService,
                              ReunionService reunionService,
                              ObservationService observationService,
                              EtapeProgressionService etapeService,
                              LivrableService livrableService,
                              CurrentUserService currentUserService,
                              AuditService auditService,
                              NotificationService notificationService) {
        this.stageService = stageService;
        this.entrepriseService = entrepriseService;
        this.etudiantService = etudiantService;
        this.enseignantService = enseignantService;
        this.reunionService = reunionService;
        this.observationService = observationService;
        this.etapeService = etapeService;
        this.livrableService = livrableService;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    /**
     * Empeche la liaison automatique du parametre d'URL {id} (identifiant du stage)
     * sur l'attribut "id" des entites enfants (Reunion, Observation, ...).
     */
    @InitBinder
    public void interdireLiaisonId(WebDataBinder binder) {
        binder.setDisallowedFields("id");
    }

    /* ----------------------- CRUD stage ----------------------- */

    @GetMapping
    public String lister(@RequestParam(required = false) StatutStage statut,
                         @RequestParam(required = false) String sujet,
                         Model model) {
        Long enseignantId = currentUserService.enseignantId();
        model.addAttribute("stages", stageService.lister(enseignantId, statut, sujet));
        model.addAttribute("statuts", StatutStage.values());
        model.addAttribute("statutSelectionne", statut);
        model.addAttribute("sujet", sujet);
        return "stages/list";
    }

    @GetMapping("/new")
    public String formulaireCreation(Model model) {
        model.addAttribute("stage", new Stage());
        preparerFormulaire(model);
        return "stages/form";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("stage") Stage stage,
                        BindingResult result,
                        @RequestParam Long entrepriseId,
                        @RequestParam(required = false) Long etudiantId,
                        @RequestParam(required = false) Long encadrantId,
                        Model model,
                        RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            preparerFormulaire(model);
            return "stages/form";
        }
        try {
            Stage cree = stageService.create(stage, entrepriseId, etudiantId);
            affecterEncadrantSiDemande(etudiantId, encadrantId);
            redirectAttributes.addFlashAttribute("message", "Stage cree avec succes.");
            return "redirect:/stages/" + cree.getId();
        } catch (BusinessException ex) {
            result.reject("business", ex.getMessage());
            preparerFormulaire(model);
            return "stages/form";
        }
    }

    @GetMapping("/{id}")
    public String consulter(@PathVariable Long id, Model model) {
        Stage stage = verifierAccesStage(id);
        model.addAttribute("stage", stage);
        model.addAttribute("reunion", new Reunion());
        model.addAttribute("observation", new Observation());
        model.addAttribute("etape", new EtapeProgression());
        model.addAttribute("livrable", new Livrable());
        model.addAttribute("enseignants", enseignantService.findAll());
        model.addAttribute("typesObservation", TypeObservation.values());
        model.addAttribute("auteurCourant", auteurCourant());
        return "stages/details";
    }

    @GetMapping("/{id}/edit")
    public String formulaireEdition(@PathVariable Long id, Model model) {
        model.addAttribute("stage", stageService.getById(id));
        preparerFormulaire(model);
        return "stages/form";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id,
                           @Valid @ModelAttribute("stage") Stage stage,
                           BindingResult result,
                           @RequestParam Long entrepriseId,
                           @RequestParam(required = false) Long etudiantId,
                           @RequestParam(required = false) Long encadrantId,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            preparerFormulaire(model);
            return "stages/form";
        }
        try {
            stageService.update(id, stage, entrepriseId, etudiantId);
            affecterEncadrantSiDemande(etudiantId, encadrantId);
            redirectAttributes.addFlashAttribute("message", "Stage mis a jour.");
            return "redirect:/stages/" + id;
        } catch (BusinessException ex) {
            result.reject("business", ex.getMessage());
            preparerFormulaire(model);
            return "stages/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String supprimer(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            stageService.delete(id);
            redirectAttributes.addFlashAttribute("message", "Stage supprime.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/stages";
    }

    /* ------------------ Suivi : sous-ressources ------------------ */

    @PostMapping("/{id}/reunions")
    public String ajouterReunion(@PathVariable Long id,
                                 @Valid @ModelAttribute("reunion") Reunion reunion,
                                 BindingResult result,
                                 RedirectAttributes redirectAttributes) {
        verifierAccesStage(id);
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", premiereErreur(result));
        } else {
            reunionService.add(id, reunion);
            auditService.enregistrer("REUNION", "Stage", id, "Nouvelle reunion de suivi");
            redirectAttributes.addFlashAttribute("message", "Reunion enregistree.");
        }
        return "redirect:/stages/" + id;
    }

    @PostMapping("/{id}/reunions/{reunionId}/delete")
    public String supprimerReunion(@PathVariable Long id,
                                   @PathVariable Long reunionId,
                                   RedirectAttributes redirectAttributes) {
        verifierAccesStage(id);
        if (!appartientAuStage(id, reunionId, TypeSousRessource.REUNION)) {
            redirectAttributes.addFlashAttribute("error",
                    "Cette reunion n'appartient pas a ce stage.");
            return "redirect:/stages/" + id;
        }
        reunionService.delete(reunionId);
        redirectAttributes.addFlashAttribute("message", "Reunion supprimee.");
        return "redirect:/stages/" + id;
    }

    @PostMapping("/{id}/observations")
    public String ajouterObservation(@PathVariable Long id,
                                     @Valid @ModelAttribute("observation") Observation observation,
                                     BindingResult result,
                                     @RequestParam(required = false) Long auteurId,
                                     RedirectAttributes redirectAttributes) {
        Stage stage = verifierAccesStage(id);
        Long enseignantCourant = currentUserService.enseignantId();
        if (enseignantCourant != null) {
            auteurId = enseignantCourant;
        }
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", premiereErreur(result));
        } else {
            observationService.add(id, auteurId, observation);
            auditService.enregistrer("OBSERVATION", "Stage", id, "Observation ajoutee");
            if (stage.getEtudiant() != null) {
                notificationService.notifierEtudiant(stage.getEtudiant().getId(), "OBSERVATION",
                        "Nouvelle observation", "Votre encadrant a ajoute une observation.",
                        "/etudiant/observations");
            }
            redirectAttributes.addFlashAttribute("message", "Observation enregistree.");
        }
        return "redirect:/stages/" + id;
    }

    @PostMapping("/{id}/etapes")
    public String ajouterEtape(@PathVariable Long id,
                               @Valid @ModelAttribute("etape") EtapeProgression etape,
                               BindingResult result,
                               RedirectAttributes redirectAttributes) {
        verifierAccesStage(id);
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", premiereErreur(result));
        } else {
            etapeService.add(id, etape);
            redirectAttributes.addFlashAttribute("message", "Etape ajoutee.");
        }
        return "redirect:/stages/" + id;
    }

    @PostMapping("/{id}/etapes/{etapeId}/valider")
    public String validerEtape(@PathVariable Long id,
                               @PathVariable Long etapeId,
                               @RequestParam(required = false) Long enseignantId,
                               RedirectAttributes redirectAttributes) {
        Stage stage = verifierAccesStage(id);
        if (!appartientAuStage(id, etapeId, TypeSousRessource.ETAPE)) {
            redirectAttributes.addFlashAttribute("error",
                    "Cette etape n'appartient pas a ce stage.");
            return "redirect:/stages/" + id;
        }
        Long enseignantCourant = currentUserService.enseignantId();
        if (enseignantCourant != null) {
            enseignantId = enseignantCourant;
        }
        try {
            etapeService.valider(etapeId, enseignantId);
            auditService.enregistrer("VALIDATION_ETAPE", "EtapeProgression", etapeId,
                    "Etape validee pour le stage #" + id);
            if (stage.getEtudiant() != null) {
                notificationService.notifierEtudiant(stage.getEtudiant().getId(), "VALIDATION",
                        "Etape validee", "Une etape de votre stage a ete validee.",
                        "/etudiant/stage");
            }
            redirectAttributes.addFlashAttribute("message", "Etape validee.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/stages/" + id;
    }

    @PostMapping("/{id}/livrables")
    public String ajouterLivrable(@PathVariable Long id,
                                  @Valid @ModelAttribute("livrable") Livrable livrable,
                                  BindingResult result,
                                  RedirectAttributes redirectAttributes) {
        verifierAccesStage(id);
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", premiereErreur(result));
        } else {
            livrableService.add(id, livrable);
            redirectAttributes.addFlashAttribute("message", "Livrable depose.");
        }
        return "redirect:/stages/" + id;
    }

    /** Decision de revue d'un livrable par l'encadrant (ou un administrateur). */
    @PostMapping("/{id}/livrables/{livrableId}/review")
    public String revoirLivrable(@PathVariable Long id,
                                 @PathVariable Long livrableId,
                                 @RequestParam StatutLivrable statut,
                                 @RequestParam(required = false) String feedback,
                                 @RequestParam(required = false) Long enseignantId,
                                 RedirectAttributes redirectAttributes) {
        Stage stage = verifierAccesStage(id);
        if (!appartientAuStage(id, livrableId, TypeSousRessource.LIVRABLE)) {
            redirectAttributes.addFlashAttribute("error",
                    "Ce livrable n'appartient pas a ce stage.");
            return "redirect:/stages/" + id;
        }
        Long enseignantCourant = currentUserService.enseignantId();
        if (enseignantCourant != null) {
            enseignantId = enseignantCourant;
        }
        try {
            livrableService.changerStatut(livrableId, statut, enseignantId, feedback);
            auditService.enregistrer("REVUE_LIVRABLE", "Livrable", livrableId,
                    "Statut: " + statut);
            if (stage.getEtudiant() != null) {
                String titre = statut == StatutLivrable.CORRECTIONS_DEMANDEES
                        ? "Corrections demandees" : "Livrable revu";
                notificationService.notifierEtudiant(stage.getEtudiant().getId(), "LIVRABLE",
                        titre, "Nouvelle decision de revue sur un livrable.",
                        "/etudiant/livrables");
            }
            redirectAttributes.addFlashAttribute("message", "Decision de revue enregistree.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/stages/" + id;
    }

    /* -------------------------- helpers ------------------------- */

    private void affecterEncadrantSiDemande(Long etudiantId, Long encadrantId) {
        if (etudiantId != null && encadrantId != null) {
            etudiantService.affecterEncadrant(etudiantId, encadrantId);
        }
    }

    /**
     * Un administrateur peut consulter tous les stages ; un enseignant
     * uniquement ceux de ses etudiants (separation des sessions).
     */
    private Stage verifierAccesStage(Long stageId) {
        Stage stage = stageService.getById(stageId);
        Long enseignantId = currentUserService.enseignantId();
        if (enseignantId != null) {
            Long encadrantId = stage.getEtudiant() != null
                    && stage.getEtudiant().getEncadrant() != null
                    ? stage.getEtudiant().getEncadrant().getId() : null;
            if (!enseignantId.equals(encadrantId)) {
                throw new AccessDeniedException(
                        "Ce stage ne fait pas partie de vos etudiants.");
            }
        }
        return stage;
    }

    private Enseignant auteurCourant() {
        return currentUserService.utilisateurCourant()
                .map(tn.iit.stages.model.Utilisateur::getEnseignant)
                .orElse(null);
    }

    private enum TypeSousRessource { REUNION, ETAPE, LIVRABLE }

    /**
     * Verifie qu'une sous-ressource (reunion, etape) appartient bien au stage
     * indique dans l'URL. Empeche un utilisateur autorise sur son propre stage
     * de manipuler une sous-ressource d'un autre stage via un identifiant
     * falsifie (controle d'acces horizontal / IDOR).
     */
    private boolean appartientAuStage(Long stageId, Long sousRessourceId,
                                      TypeSousRessource type) {
        return switch (type) {
            case REUNION -> reunionService.findByStage(stageId).stream()
                    .anyMatch(r -> r.getId() != null && r.getId().equals(sousRessourceId));
            case ETAPE -> etapeService.findByStage(stageId).stream()
                    .anyMatch(e -> e.getId() != null && e.getId().equals(sousRessourceId));
            case LIVRABLE -> livrableService.findByStage(stageId).stream()
                    .anyMatch(l -> l.getId() != null && l.getId().equals(sousRessourceId));
        };
    }

    private void preparerFormulaire(Model model) {
        model.addAttribute("entreprises", entrepriseService.findAll());
        model.addAttribute("etudiants", etudiantService.findAll());
        model.addAttribute("enseignants", enseignantService.findAll());
        model.addAttribute("statuts", StatutStage.values());
    }

    private String premiereErreur(BindingResult result) {
        return result.getAllErrors().isEmpty()
                ? "Donnees invalides."
                : result.getAllErrors().get(0).getDefaultMessage();
    }
}

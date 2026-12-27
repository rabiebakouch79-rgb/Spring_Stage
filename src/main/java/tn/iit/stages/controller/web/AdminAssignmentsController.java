package tn.iit.stages.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.service.AuditService;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.EtudiantService;

import java.util.List;

/**
 * Centre d'affectation (administrateur) : etudiants sans encadrant, etudiants
 * affectes, (re)affectation, desaffectation et charge de supervision.
 * Le perimetre est reserve au role ADMIN par la configuration de securite.
 */
@Controller
@RequestMapping("/admin/assignments")
public class AdminAssignmentsController {

    private final EtudiantService etudiantService;
    private final EnseignantService enseignantService;
    private final AuditService auditService;

    public AdminAssignmentsController(EtudiantService etudiantService,
                                      EnseignantService enseignantService,
                                      AuditService auditService) {
        this.etudiantService = etudiantService;
        this.enseignantService = enseignantService;
        this.auditService = auditService;
    }

    @GetMapping
    public String lister(@RequestParam(required = false) String q, Model model) {
        List<Etudiant> sansEncadrant = etudiantService.findSansEncadrant();
        List<Etudiant> assignes = etudiantService.findAll().stream()
                .filter(e -> e.getEncadrant() != null)
                .toList();

        if (q != null && !q.isBlank()) {
            String mc = q.trim().toLowerCase();
            sansEncadrant = sansEncadrant.stream().filter(e -> correspond(e, mc)).toList();
            assignes = assignes.stream().filter(e -> correspond(e, mc)).toList();
        }

        model.addAttribute("sansEncadrant", sansEncadrant);
        model.addAttribute("assignes", assignes);
        model.addAttribute("enseignants", enseignantService.findAll());
        model.addAttribute("charge", etudiantService.chargeParEnseignant());
        model.addAttribute("q", q);
        return "admin/assignments";
    }

    @PostMapping("/assign")
    public String assigner(@RequestParam Long etudiantId,
                           @RequestParam Long enseignantId,
                           RedirectAttributes redirectAttributes) {
        try {
            etudiantService.affecterEncadrant(etudiantId, enseignantId);
            auditService.enregistrer("AFFECTATION", "Etudiant", etudiantId,
                    "Enseignant #" + enseignantId + " affecte");
            redirectAttributes.addFlashAttribute("message", "Enseignant affecte avec succes.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/assignments";
    }

    @PostMapping("/unassign")
    public String desaffecter(@RequestParam Long etudiantId,
                              RedirectAttributes redirectAttributes) {
        try {
            etudiantService.affecterEncadrant(etudiantId, null);
            auditService.enregistrer("DESAFFECTATION", "Etudiant", etudiantId,
                    "Encadrant retire");
            redirectAttributes.addFlashAttribute("message", "Affectation retiree.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/assignments";
    }

    private boolean correspond(Etudiant e, String mc) {
        return contient(e.getNom(), mc) || contient(e.getPrenom(), mc)
                || contient(e.getEmail(), mc) || contient(e.getNumeroEtudiant(), mc);
    }

    private boolean contient(String valeur, String mc) {
        return valeur != null && valeur.toLowerCase().contains(mc);
    }
}

package tn.iit.stages.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import tn.iit.stages.service.AuditService;

/**
 * Journal d'activite (administrateur) : lecture seule des evenements d'audit
 * persistants generes par les operations metier.
 */
@Controller
@RequestMapping("/admin")
public class AdminActivitiesController {

    private final AuditService auditService;

    public AdminActivitiesController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/activities")
    public String activities(Model model) {
        model.addAttribute("events", auditService.derniers());
        return "admin/activities";
    }
}

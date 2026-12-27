package tn.iit.stages.controller.web;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import tn.iit.stages.service.NotificationService;

/**
 * Boite de notifications de l'utilisateur connecte. Chaque utilisateur ne voit
 * et ne marque que ses propres notifications (filtre par email de session).
 */
@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public String lister(Model model) {
        String email = emailCourant();
        model.addAttribute("notifications", notificationService.pourEmail(email));
        model.addAttribute("nonLues", notificationService.nonLues(email));
        return "notifications/index";
    }

    @PostMapping("/{id}/read")
    public String marquerLu(@PathVariable Long id) {
        notificationService.marquerLu(id, emailCourant());
        return "redirect:/notifications";
    }

    @PostMapping("/read-all")
    public String toutMarquerLu() {
        notificationService.marquerToutLu(emailCourant());
        return "redirect:/notifications";
    }

    private String emailCourant() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return "";
        }
        return auth.getName();
    }
}

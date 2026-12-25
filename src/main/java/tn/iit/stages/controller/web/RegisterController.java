package tn.iit.stages.controller.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.dto.InscriptionForm;
import tn.iit.stages.exception.BusinessException;
import tn.iit.stages.model.Role;
import tn.iit.stages.service.UtilisateurService;

import java.util.List;

/**
 * Inscription publique : cree un compte ETUDIANT ou ENSEIGNANT et la fiche
 * metier associee. Le compte ADMIN est reserve a l'initialisation.
 */
@Controller
public class RegisterController {

    private final UtilisateurService utilisateurService;

    public RegisterController(UtilisateurService utilisateurService) {
        this.utilisateurService = utilisateurService;
    }

    @GetMapping("/register")
    public String formulaire(Model model) {
        if (!model.containsAttribute("inscription")) {
            model.addAttribute("inscription", new InscriptionForm());
        }
        preparerModel(model);
        return "register";
    }

    @PostMapping("/register")
    public String inscrire(@Valid @ModelAttribute("inscription") InscriptionForm inscription,
                           BindingResult result,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        if (inscription.getMotDePasse() != null
                && !inscription.getMotDePasse().equals(inscription.getConfirmation())) {
            result.rejectValue("confirmation", "mismatch",
                    "Les deux mots de passe ne correspondent pas.");
        }
        if (result.hasErrors()) {
            preparerModel(model);
            return "register";
        }
        try {
            utilisateurService.inscrire(inscription);
        } catch (BusinessException ex) {
            result.reject("business", ex.getMessage());
            preparerModel(model);
            return "register";
        }
        redirectAttributes.addFlashAttribute("message",
                "Compte cree avec succes. Vous pouvez maintenant vous connecter.");
        return "redirect:/login?inscription=ok";
    }

    private void preparerModel(Model model) {
        model.addAttribute("roles", List.of(Role.ETUDIANT, Role.ENSEIGNANT));
    }
}

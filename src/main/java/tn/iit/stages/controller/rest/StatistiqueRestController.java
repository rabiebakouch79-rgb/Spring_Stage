package tn.iit.stages.controller.rest;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.config.CurrentUserService;
import tn.iit.stages.dto.StatistiquesDto;
import tn.iit.stages.dto.StatistiquesEnseignantDto;
import tn.iit.stages.dto.StatistiquesEtudiantDto;
import tn.iit.stages.service.StatistiquesService;

/**
 * Indicateurs agreges par role.
 *
 * <ul>
 *   <li>{@code GET /api/statistiques} et {@code /api/statistiques/admin} :
 *       vue globale (ADMIN) ;</li>
 *   <li>{@code GET /api/statistiques/enseignant} : perimetre de l'enseignant
 *       connecte (un ADMIN peut cibler un enseignant via {@code ?enseignantId=}) ;</li>
 *   <li>{@code GET /api/statistiques/etudiant} : perimetre de l'etudiant
 *       connecte (un ADMIN peut cibler un etudiant via {@code ?etudiantId=}).</li>
 * </ul>
 *
 * <p>Les identifiants cibles ne sont acceptes que pour un administrateur :
 * un enseignant ou un etudiant ne peut lire que ses propres indicateurs.</p>
 */
@RestController
@RequestMapping("/api/statistiques")
public class StatistiqueRestController {

    private final StatistiquesService statistiquesService;
    private final CurrentUserService currentUserService;

    public StatistiqueRestController(StatistiquesService statistiquesService,
                                     CurrentUserService currentUserService) {
        this.statistiquesService = statistiquesService;
        this.currentUserService = currentUserService;
    }

    @GetMapping({"", "/admin"})
    public StatistiquesDto statistiques() {
        return statistiquesService.admin();
    }

    @GetMapping("/enseignant")
    public StatistiquesEnseignantDto statistiquesEnseignant(
            @RequestParam(required = false) Long enseignantId) {
        Long cible = enseignantId;
        if (!currentUserService.estAdmin()) {
            Long courant = currentUserService.enseignantId();
            if (courant == null || (enseignantId != null && !courant.equals(enseignantId))) {
                throw new AccessDeniedException(
                        "Acces interdit : statistiques d'un autre enseignant.");
            }
            cible = courant;
        }
        if (cible == null) {
            throw new AccessDeniedException("Aucune fiche enseignant associee a ce compte.");
        }
        return statistiquesService.enseignant(cible);
    }

    @GetMapping("/etudiant")
    public StatistiquesEtudiantDto statistiquesEtudiant(
            @RequestParam(required = false) Long etudiantId) {
        Long cible = etudiantId;
        if (!currentUserService.estAdmin()) {
            Long courant = currentUserService.etudiantId();
            if (courant == null || (etudiantId != null && !courant.equals(etudiantId))) {
                throw new AccessDeniedException(
                        "Acces interdit : statistiques d'un autre etudiant.");
            }
            cible = courant;
        }
        if (cible == null) {
            throw new AccessDeniedException("Aucune fiche etudiante associee a ce compte.");
        }
        return statistiquesService.etudiant(cible);
    }
}

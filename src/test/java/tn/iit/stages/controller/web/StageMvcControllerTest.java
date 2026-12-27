package tn.iit.stages.controller.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Entreprise;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Livrable;
import tn.iit.stages.model.Observation;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.StatutLivrable;
import tn.iit.stages.model.StatutStage;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EntrepriseRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.LivrableRepository;
import tn.iit.stages.repository.NotificationRepository;
import tn.iit.stages.repository.ObservationRepository;
import tn.iit.stages.repository.ReunionRepository;
import tn.iit.stages.repository.StageRepository;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test de non-regression : le parametre d'URL {id} (stage) ne doit pas etre
 * lie a l'attribut "id" de l'entite enfant (Reunion), sinon Hibernate la
 * considere comme detachee ("detached entity passed to persist").
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "admin@iit.tn", roles = "ADMIN")
class StageMvcControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StageRepository stageRepository;

    @Autowired
    private ReunionRepository reunionRepository;

    @Autowired
    private EntrepriseRepository entrepriseRepository;

    @Autowired
    private EtudiantRepository etudiantRepository;

    @Autowired
    private EnseignantRepository enseignantRepository;

    @Autowired
    private ObservationRepository observationRepository;

    @Autowired
    private LivrableRepository livrableRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    void ajouteUneReunionDepuisLeFormulaire() throws Exception {
        Stage stage = stageRepository.findAll().get(0);
        long nombreAvant = reunionRepository.count();

        mockMvc.perform(post("/stages/{id}/reunions", stage.getId())
                        .with(csrf())
                        .param("dateReunion", "2026-12-01")
                        .param("objet", "Reunion de test MVC")
                        .param("compteRendu", "Compte rendu de test"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/stages/" + stage.getId()));

        assertThat(reunionRepository.count()).isEqualTo(nombreAvant + 1);
    }

    @Test
    @WithMockUser(username = "mohamed.zayani@iit.tn", roles = "ENSEIGNANT")
    void unEnseignantApprouveUnLivrableDeSonEtudiant() throws Exception {
        Livrable livrable = livrableRepository.findAll().stream()
                .filter(l -> l.getStage() != null && l.getStage().getEtudiant() != null
                        && l.getStage().getEtudiant().getEncadrant() != null
                        && "mohamed.zayani@iit.tn".equals(
                        l.getStage().getEtudiant().getEncadrant().getEmail()))
                .findFirst().orElseThrow();
        Long stageId = livrable.getStage().getId();

        mockMvc.perform(post("/stages/{id}/livrables/{lid}/review", stageId, livrable.getId())
                        .with(csrf())
                        .param("statut", "APPROUVE")
                        .param("feedback", "Travail conforme"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/stages/" + stageId));

        Livrable relu = livrableRepository.findById(livrable.getId()).orElseThrow();
        assertThat(relu.getStatut()).isEqualTo(StatutLivrable.APPROUVE);
        assertThat(relu.getRevuPar()).isNotNull();
        assertThat(relu.getRevuPar().getEmail()).isEqualTo("mohamed.zayani@iit.tn");
        assertThat(relu.getFeedback()).isEqualTo("Travail conforme");
    }

    @Test
    void affecteUnEncadrantDepuisLeFormulaireDeStage() throws Exception {
        Entreprise entreprise = entrepriseRepository.findAll().get(0);
        Enseignant enseignant = enseignantRepository.findAll().get(0);
        long marqueur = System.currentTimeMillis();

        Etudiant etudiant = etudiantRepository.save(new Etudiant(
                "Test", "Encadrant", "encadrant." + marqueur + "@iit.tn",
                "+216 00 000 010", "ETU-ENC-" + marqueur, "GL", "1ere annee"));
        Long etudiantId = etudiant.getId();

        try {
            mockMvc.perform(post("/stages")
                            .with(csrf())
                            .param("sujet", "Stage test encadrant")
                            .param("description", "Test d'affectation")
                            .param("dateDebut", "2027-01-04")
                            .param("dateFin", "2027-05-31")
                            .param("statut", "EN_ATTENTE")
                            .param("entrepriseId", entreprise.getId().toString())
                            .param("etudiantId", etudiantId.toString())
                            .param("encadrantId", enseignant.getId().toString()))
                    .andExpect(status().is3xxRedirection());

            Etudiant relu = etudiantRepository.findById(etudiantId).orElseThrow();
            assertThat(relu.getEncadrant()).isNotNull();
            assertThat(relu.getEncadrant().getId()).isEqualTo(enseignant.getId());
        } finally {
            stageRepository.findFirstByEtudiantId(etudiantId).ifPresent(stage -> {
                stage.setEtudiant(null);
                stageRepository.saveAndFlush(stage);
                stageRepository.delete(stage);
            });
            etudiantRepository.findById(etudiantId).ifPresent(supprime -> {
                supprime.setStage(null);
                supprime.setEncadrant(null);
                etudiantRepository.saveAndFlush(supprime);
                etudiantRepository.delete(supprime);
            });
        }
    }

    @Test
    @WithMockUser(username = "mohamed.zayani@iit.tn", roles = "ENSEIGNANT")
    void lAuteurDUneObservationEstToujoursLEnseignantConnecte() throws Exception {
        Enseignant zayani = enseignantRepository
                .findByEmail("mohamed.zayani@iit.tn").orElseThrow();
        Enseignant autre = enseignantRepository.findAll().stream()
                .filter(e -> !e.getId().equals(zayani.getId()))
                .findFirst().orElseThrow();
        Stage stage = stageRepository.findAll().stream()
                .filter(s -> s.getEtudiant() != null
                        && s.getEtudiant().getEncadrant() != null
                        && zayani.getId().equals(s.getEtudiant().getEncadrant().getId()))
                .findFirst().orElseThrow();

        mockMvc.perform(post("/stages/{id}/observations", stage.getId())
                        .with(csrf())
                        .param("dateObservation", "2026-12-20")
                        .param("contenu", "Observation test auteur")
                        .param("type", "OBSERVATION")
                        .param("auteurId", autre.getId().toString()))
                .andExpect(status().is3xxRedirection());

        Observation derniere = observationRepository
                .findByStageIdOrderByDateObservationDesc(stage.getId()).get(0);
        assertThat(derniere.getAuteur()).isNotNull();
        assertThat(derniere.getAuteur().getId()).isEqualTo(zayani.getId());

        String emailEtudiant = stage.getEtudiant().getEmail();
        assertThat(notificationRepository.findAll().stream()
                .anyMatch(n -> "OBSERVATION".equals(n.getType())
                        && emailEtudiant.equalsIgnoreCase(n.getDestinataireEmail())))
                .isTrue();
    }

    @Test
    @WithMockUser(username = "mohamed.zayani@iit.tn", roles = "ENSEIGNANT")
    void unEnseignantNeVoitDansLaListeQueSesStages() throws Exception {
        Stage propreStage = stageRepository.findAll().stream()
                .filter(s -> s.getEtudiant() != null && s.getEtudiant().getEncadrant() != null
                        && "mohamed.zayani@iit.tn".equals(s.getEtudiant().getEncadrant().getEmail()))
                .findFirst().orElseThrow();
        Stage autreStage = stageRepository.findAll().stream()
                .filter(s -> s.getEtudiant() != null && s.getEtudiant().getEncadrant() != null
                        && !"mohamed.zayani@iit.tn".equals(s.getEtudiant().getEncadrant().getEmail()))
                .findFirst().orElseThrow();

        mockMvc.perform(get("/stages"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(propreStage.getEtudiant().getNomComplet())))
                .andExpect(content().string(not(containsString(autreStage.getEtudiant().getNomComplet()))));
    }

    @Test
    @WithMockUser(username = "mohamed.zayani@iit.tn", roles = "ENSEIGNANT")
    void unEnseignantNePeutPasOuvrirLeStageDUnAutre() throws Exception {
        Stage autreStage = stageRepository.findAll().stream()
                .filter(s -> s.getEtudiant() != null
                        && s.getEtudiant().getEncadrant() != null
                        && !"mohamed.zayani@iit.tn"
                        .equals(s.getEtudiant().getEncadrant().getEmail()))
                .findFirst().orElseThrow();

        mockMvc.perform(get("/stages/{id}", autreStage.getId()))
                .andExpect(status().isForbidden());
    }

    /**
     * Controle horizontal : un enseignant ne doit pas pouvoir supprimer une
     * reunion appartenant a un autre stage en fournissant l'identifiant de
     * cette reunion avec l'identifiant de son propre stage.
     */
    @Test
    @WithMockUser(username = "mohamed.zayani@iit.tn", roles = "ENSEIGNANT")
    void unEnseignantNePeutPasSupprimerUneReunionDUnAutreStage() throws Exception {
        Entreprise entreprise = entrepriseRepository.findAll().get(0);
        Enseignant autre = enseignantRepository.findAll().stream()
                .filter(e -> !"mohamed.zayani@iit.tn".equals(e.getEmail()))
                .findFirst().orElseThrow();
        Stage propreStage = stageRepository.findAll().stream()
                .filter(s -> s.getEtudiant() != null && s.getEtudiant().getEncadrant() != null
                        && "mohamed.zayani@iit.tn".equals(s.getEtudiant().getEncadrant().getEmail()))
                .findFirst().orElseThrow();

        long marqueur = System.currentTimeMillis();
        Etudiant etudiant = etudiantRepository.save(new Etudiant("Etranger", "Test",
                "foreign." + marqueur + "@iit.tn", "+216 00 000 011",
                "ETU-FOR-" + marqueur, "GL", "1ere annee"));
        etudiant.setEncadrant(autre);
        etudiantRepository.saveAndFlush(etudiant);

        Stage stageEtranger = new Stage("Stage etranger", "",
                LocalDate.now(), LocalDate.now().plusDays(30), StatutStage.EN_COURS);
        stageEtranger.setEntreprise(entreprise);
        stageEtranger.setEtudiant(etudiant);
        etudiant.setStage(stageEtranger);
        Reunion reunionEtrangere = new Reunion(LocalDate.now(), "Reunion etrangere", "");
        stageEtranger.addReunion(reunionEtrangere);
        stageRepository.saveAndFlush(stageEtranger);
        Long reunionEtrangereId = reunionEtrangere.getId();

        try {
            mockMvc.perform(post("/stages/{id}/reunions/{reunionId}/delete",
                            propreStage.getId(), reunionEtrangereId)
                            .with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/stages/" + propreStage.getId()));

            assertThat(reunionRepository.existsById(reunionEtrangereId)).isTrue();
        } finally {
            stageRepository.findById(stageEtranger.getId()).ifPresent(s -> {
                s.setEtudiant(null);
                stageRepository.saveAndFlush(s);
                stageRepository.delete(s);
            });
            etudiantRepository.findById(etudiant.getId()).ifPresent(e -> {
                e.setStage(null);
                e.setEncadrant(null);
                etudiantRepository.saveAndFlush(e);
                etudiantRepository.delete(e);
            });
        }
    }
}

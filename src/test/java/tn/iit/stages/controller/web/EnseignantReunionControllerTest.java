package tn.iit.stages.controller.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.Stage;
import tn.iit.stages.repository.ReunionRepository;
import tn.iit.stages.repository.StageRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Reunions enseignant : planification persistee, perimetre respecte (pas de
 * reunion sur le stage d'un autre enseignant).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EnseignantReunionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StageRepository stageRepository;

    @Autowired
    private ReunionRepository reunionRepository;

    private Stage stageDeZayani() {
        return stageRepository.findAll().stream()
                .filter(s -> s.getEtudiant() != null && s.getEtudiant().getEncadrant() != null
                        && "mohamed.zayani@iit.tn".equals(s.getEtudiant().getEncadrant().getEmail()))
                .findFirst().orElseThrow();
    }

    private Stage stageDUnAutre() {
        return stageRepository.findAll().stream()
                .filter(s -> s.getEtudiant() != null && s.getEtudiant().getEncadrant() != null
                        && !"mohamed.zayani@iit.tn".equals(s.getEtudiant().getEncadrant().getEmail()))
                .findFirst().orElseThrow();
    }

    @Test
    @WithMockUser(username = "mohamed.zayani@iit.tn", roles = "ENSEIGNANT")
    void laPageReunionsEstAccessible() throws Exception {
        mockMvc.perform(get("/enseignant/reunions"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Reunions de suivi")));
    }

    @Test
    @WithMockUser(username = "mohamed.zayani@iit.tn", roles = "ENSEIGNANT")
    void planifieUneReunionPourSonEtudiant() throws Exception {
        Stage stage = stageDeZayani();
        long avant = reunionRepository.count();
        String objet = "Reunion planifiee test " + System.currentTimeMillis();

        mockMvc.perform(post("/enseignant/reunions")
                        .with(csrf())
                        .param("stageId", stage.getId().toString())
                        .param("dateReunion", "2027-03-15")
                        .param("heure", "10:30")
                        .param("objet", objet)
                        .param("lieu", "Bureau 12")
                        .param("lienVisio", "https://meet.example.com/x"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/enseignant/reunions"));

        assertThat(reunionRepository.count()).isEqualTo(avant + 1);
        List<Reunion> reunions = reunionRepository.findByStage_Etudiant_Encadrant_IdOrderByDateReunionDesc(
                stage.getEtudiant().getEncadrant().getId());
        Reunion creee = reunions.stream().filter(r -> objet.equals(r.getObjet())).findFirst().orElseThrow();
        assertThat(creee.getHeure()).isNotNull();
        assertThat(creee.getLieu()).isEqualTo("Bureau 12");
        assertThat(creee.getStatutLibelle()).isEqualTo("Planifiee");

        reunionRepository.deleteById(creee.getId());
    }

    @Test
    @WithMockUser(username = "mohamed.zayani@iit.tn", roles = "ENSEIGNANT")
    void nePeutPasPlanifierSurLeStageDUnAutre() throws Exception {
        Stage autre = stageDUnAutre();
        long avant = reunionRepository.count();

        mockMvc.perform(post("/enseignant/reunions")
                        .with(csrf())
                        .param("stageId", autre.getId().toString())
                        .param("dateReunion", "2027-03-15")
                        .param("objet", "Interdit"))
                .andExpect(status().isForbidden());

        assertThat(reunionRepository.count()).isEqualTo(avant);
    }
}

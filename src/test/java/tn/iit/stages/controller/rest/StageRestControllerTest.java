package tn.iit.stages.controller.rest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Entreprise;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.StatutStage;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.StageService;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StageRestController.class)
@WithMockUser(username = "admin@iit.tn", roles = "ADMIN")
class StageRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StageService stageService;

    @MockitoBean
    private EtudiantService etudiantService;

    @Test
    void retourneLaListeDesStages() throws Exception {
        when(stageService.findByStatut(null)).thenReturn(List.of());

        mockMvc.perform(get("/api/stages"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void retourne404SiLeStageEstInconnu() throws Exception {
        when(stageService.getById(99L))
                .thenThrow(ResourceNotFoundException.of("Stage", 99L));

        mockMvc.perform(get("/api/stages/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void retourne400PourUnParametreInvalide() throws Exception {
        mockMvc.perform(get("/api/stages").param("statut", "STATUT_INCONNU"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void affecteLEncadrantLorsDeLaCreation() throws Exception {
        Stage stage = new Stage("Sujet", "Description",
                LocalDate.of(2027, 1, 4), LocalDate.of(2027, 6, 30), StatutStage.EN_ATTENTE);
        stage.setId(10L);
        Entreprise entreprise = new Entreprise("ACME", "IT", "Contact",
                "+216 70 000 000", "contact@acme.tn", "Tunis");
        entreprise.setId(1L);
        Enseignant enseignant = new Enseignant("Zayani", "Mohamed", "z@iit.tn",
                "+216 98 000 000", "Maitre", "GL");
        enseignant.setId(3L);
        Etudiant etudiant = new Etudiant("Ben Ali", "Sara", "sara@iit.tn",
                "+216 55 000 000", "ETU-1", "GL", "3eme");
        etudiant.setId(2L);
        etudiant.setEncadrant(enseignant);
        stage.setEntreprise(entreprise);
        stage.setEtudiant(etudiant);

        when(stageService.create(any(Stage.class), eq(1L), eq(2L))).thenReturn(stage);
        when(stageService.getById(10L)).thenReturn(stage);

        mockMvc.perform(post("/api/stages")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sujet\":\"Stage test\",\"dateDebut\":\"2027-01-04\","
                                + "\"dateFin\":\"2027-06-30\",\"statut\":\"EN_ATTENTE\","
                                + "\"entrepriseId\":1,\"etudiantId\":2,\"encadrantId\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.encadrantId").value(3));

        verify(etudiantService).affecterEncadrant(2L, 3L);
    }
}

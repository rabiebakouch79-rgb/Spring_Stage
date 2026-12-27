package tn.iit.stages.controller.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.repository.AuditEventRepository;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EtudiantRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Centre d'affectation : page reservee a l'admin et affectation persistee.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminAssignmentsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EtudiantRepository etudiantRepository;

    @Autowired
    private EnseignantRepository enseignantRepository;

    @Autowired
    private AuditEventRepository auditEventRepository;

    @Test
    @WithMockUser(username = "admin@iit.tn", roles = "ADMIN")
    void laPageAffectationsEstAccessibleALAdmin() throws Exception {
        mockMvc.perform(get("/admin/assignments"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Centre d'affectation")));
    }

    @Test
    @WithMockUser(username = "admin@iit.tn", roles = "ADMIN")
    void affecteUnEtudiantAUnEnseignant() throws Exception {
        Enseignant enseignant = enseignantRepository.findAll().get(0);
        long marqueur = System.currentTimeMillis();
        Etudiant etudiant = etudiantRepository.save(new Etudiant("Sans", "Encadrant",
                "sans.encadrant." + marqueur + "@iit.tn", "+216 00 000 012",
                "ETU-AFF-" + marqueur, "GL", "1ere annee"));

        try {
            mockMvc.perform(post("/admin/assignments/assign")
                            .with(csrf())
                            .param("etudiantId", etudiant.getId().toString())
                            .param("enseignantId", enseignant.getId().toString()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/assignments"));

            Etudiant relu = etudiantRepository.findById(etudiant.getId()).orElseThrow();
            assertThat(relu.getEncadrant()).isNotNull();
            assertThat(relu.getEncadrant().getId()).isEqualTo(enseignant.getId());
            assertThat(auditEventRepository.findAllByOrderByHorodatageDesc().stream()
                    .anyMatch(ev -> "AFFECTATION".equals(ev.getAction())
                            && etudiant.getId().equals(ev.getEntiteId())))
                    .isTrue();
        } finally {
            etudiantRepository.findById(etudiant.getId()).ifPresent(e -> {
                e.setEncadrant(null);
                e.setStage(null);
                etudiantRepository.saveAndFlush(e);
                etudiantRepository.delete(e);
            });
        }
    }

    @Test
    @WithMockUser(username = "etudiant@iit.tn", roles = "ETUDIANT")
    void unEtudiantNePeutPasAccederAuxAffectations() throws Exception {
        mockMvc.perform(get("/admin/assignments"))
                .andExpect(status().isForbidden());
    }
}

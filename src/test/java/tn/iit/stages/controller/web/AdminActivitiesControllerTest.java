package tn.iit.stages.controller.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.model.AuditEvent;
import tn.iit.stages.repository.AuditEventRepository;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Journal d'audit : persistance, affichage pour l'admin et restriction d'acces.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminActivitiesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuditEventRepository auditEventRepository;

    @Test
    @WithMockUser(username = "admin@iit.tn", roles = "ADMIN")
    void afficheLesEvenementsPersistes() throws Exception {
        String marqueur = "marqueur-audit-" + System.currentTimeMillis();
        auditEventRepository.save(new AuditEvent("admin@iit.tn", "TEST_AUDIT",
                "AuditEvent", 1L, marqueur));

        mockMvc.perform(get("/admin/activities"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(marqueur)));
    }

    @Test
    @WithMockUser(username = "etudiant@iit.tn", roles = "ETUDIANT")
    void unEtudiantNePeutPasLireLeJournal() throws Exception {
        mockMvc.perform(get("/admin/activities"))
                .andExpect(status().isForbidden());
    }
}

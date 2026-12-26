package tn.iit.stages.controller.rest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.repository.EnseignantRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controle serveur des indicateurs par role : acces anonyme, admin, croisement
 * enseignant, et refus des roles non autorises sur l'API globale.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StatistiquesApiSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EnseignantRepository enseignantRepository;

    private Enseignant enseignantExistant() {
        return enseignantRepository.findByEmail("prof.stats@iit.tn").orElseGet(() ->
                enseignantRepository.save(new Enseignant("Stats", "Prof", "prof.stats@iit.tn",
                        "+216 00 000 009", "Maitre", "Test")));
    }

    @Test
    void anonymeRedirigeVersLaConnexion() throws Exception {
        mockMvc.perform(get("/api/statistiques"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(username = "admin@iit.tn", roles = "ADMIN")
    void adminLitLesIndicateursGlobaux() throws Exception {
        mockMvc.perform(get("/api/statistiques"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEtudiants").exists())
                .andExpect(jsonPath("$.stagesParStatut").exists())
                .andExpect(jsonPath("$.avancementParTranche").exists());
    }

    @Test
    @WithMockUser(username = "etudiant@iit.tn", roles = "ETUDIANT")
    void etudiantNePeutPasLireLAPIAdmin() throws Exception {
        mockMvc.perform(get("/api/statistiques"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@iit.tn", roles = "ADMIN")
    void adminLitLesIndicateursDUnEnseignant() throws Exception {
        Enseignant enseignant = enseignantExistant();
        mockMvc.perform(get("/api/statistiques/enseignant").param("enseignantId", enseignant.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enseignantId").value(enseignant.getId()))
                .andExpect(jsonPath("$.etudiants").isArray());
    }

    @Test
    @WithMockUser(username = "autre.prof@iit.tn", roles = "ENSEIGNANT")
    void enseignantNePeutPasLireUnAutrePerimetre() throws Exception {
        Enseignant enseignant = enseignantExistant();
        mockMvc.perform(get("/api/statistiques/enseignant").param("enseignantId", enseignant.getId().toString()))
                .andExpect(status().isForbidden());
    }
}

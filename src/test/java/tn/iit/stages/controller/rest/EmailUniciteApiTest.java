package tn.iit.stages.controller.rest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Utilisateur;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.UtilisateurRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Unicite de l'email a travers les trois tables : etudiant, enseignant et
 * comptes (utilisateurs). Couvre create, update, casse differente et
 * synchronisation du compte lors d'un changement d'email de profil.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "admin@iit.tn", roles = "ADMIN")
class EmailUniciteApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EtudiantRepository etudiantRepository;

    @Autowired
    private EnseignantRepository enseignantRepository;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    private String email(String prefixe) {
        return prefixe + "." + System.nanoTime() + "@iit.tn";
    }

    @Test
    void unEnseignantNePeutPasPrendreLEmailDUneEtudiante() throws Exception {
        String mail = email("cross.teacher");
        Etudiant etudiant = etudiantRepository.save(new Etudiant(
                "Cross", "Student", mail, "+216 00 000 000",
                "ETU-CROSS-" + System.nanoTime(), "GL", "1ere annee"));
        try {
            mockMvc.perform(post("/api/enseignants")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nom\":\"Cross\",\"prenom\":\"Prof\",\"email\":\""
                                    + mail.toUpperCase()
                                    + "\",\"grade\":\"Maitre\",\"specialite\":\"GL\"}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail", containsString("etudiant")));
        } finally {
            etudiantRepository.delete(etudiant);
        }
    }

    @Test
    void unEtudiantNePeutPasPrendreLEmailDUnEnseignant() throws Exception {
        String mail = email("cross.student");
        Enseignant enseignant = enseignantRepository.save(new Enseignant(
                "Cross", "Prof", mail, "+216 00 000 000", "Maitre", "GL"));
        try {
            mockMvc.perform(post("/api/etudiants")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nom\":\"Cross\",\"prenom\":\"Student\",\"email\":\""
                                    + mail.toUpperCase()
                                    + "\",\"numeroEtudiant\":\"ETU-CROSS-" + System.nanoTime()
                                    + "\",\"filiere\":\"GL\",\"niveau\":\"1ere annee\"}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail", containsString("enseignant")));
        } finally {
            enseignantRepository.delete(enseignant);
        }
    }

    @Test
    void unProfilNePeutPasPrendreLEmailDUnCompte() throws Exception {
        mockMvc.perform(post("/api/etudiants")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Compte\",\"prenom\":\"Admin\","
                                + "\"email\":\"admin@iit.tn\","
                                + "\"numeroEtudiant\":\"ETU-ADMIN-" + System.nanoTime() + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("compte")));
    }

    @Test
    void modifierLEmailDUneEtudianteSynchroniseSonCompte() throws Exception {
        String ancien = email("sync.old");
        String nouveau = email("sync.new");
        String numero = "ETU-SYNC-" + System.nanoTime();

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("nom", "Sync")
                        .param("prenom", "Etudiant")
                        .param("email", ancien)
                        .param("telephone", "+216 00 000 000")
                        .param("motDePasse", "secret123")
                        .param("confirmation", "secret123")
                        .param("role", "ETUDIANT")
                        .param("numeroEtudiant", numero)
                        .param("filiere", "GL")
                        .param("niveau", "1ere annee"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?inscription=ok"));

        Etudiant etudiant = etudiantRepository.findByEmail(ancien).orElseThrow();
        try {
            mockMvc.perform(put("/api/etudiants/{id}", etudiant.getId())
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nom\":\"Sync\",\"prenom\":\"Etudiant\","
                                    + "\"email\":\"" + nouveau + "\","
                                    + "\"numeroEtudiant\":\"" + numero + "\","
                                    + "\"filiere\":\"GL\",\"niveau\":\"1ere annee\"}"))
                    .andExpect(status().isOk());

            assertThat(utilisateurRepository.findByEmail(nouveau)).isPresent();
            assertThat(utilisateurRepository.findByEmail(ancien)).isEmpty();
        } finally {
            utilisateurRepository.findByEtudiantId(etudiant.getId())
                    .ifPresent(compte -> utilisateurRepository.delete(compte));
            etudiantRepository.findById(etudiant.getId())
                    .ifPresent(supprime -> etudiantRepository.delete(supprime));
        }
    }
}

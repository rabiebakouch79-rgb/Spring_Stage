package tn.iit.stages.controller.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.repository.UtilisateurRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Authentification par session : connexion administrateur, echec de
 * connexion et inscription publique.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Test
    void connexionAdministrateurRedirigeVersLeTableauDeBord() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "admin@iit.tn")
                        .param("password", "Admin@2026"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"));
    }

    @Test
    void mauvaisMotDePasseRedirigeVersLaPageDErreur() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "admin@iit.tn")
                        .param("password", "mauvais-mot-de-passe"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void inscriptionCreeUnCompteEtudiant() throws Exception {
        String email = "nouveau." + System.currentTimeMillis() + "@iit.tn";
        String numero = "ETU-" + System.currentTimeMillis();

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("nom", "Nouveau")
                        .param("prenom", "Etudiant")
                        .param("email", email)
                        .param("telephone", "+216 00 000 003")
                        .param("motDePasse", "secret123")
                        .param("confirmation", "secret123")
                        .param("role", "ETUDIANT")
                        .param("numeroEtudiant", numero)
                        .param("filiere", "Genie Logiciel")
                        .param("niveau", "1ere annee"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?inscription=ok"));

        assertThat(utilisateurRepository.findByEmail(email)).isPresent();
    }

    @Test
    void inscriptionRefuseeSiEmailDejaUtilise() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("nom", "Doublon")
                        .param("prenom", "Compte")
                        .param("email", "admin@iit.tn")
                        .param("motDePasse", "secret123")
                        .param("confirmation", "secret123")
                        .param("role", "ETUDIANT")
                        .param("numeroEtudiant", "ETU-DOUBLON-" + System.currentTimeMillis()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("deja utilise")));
    }
}

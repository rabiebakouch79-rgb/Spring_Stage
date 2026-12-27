package tn.iit.stages.controller.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Role;
import tn.iit.stages.model.Utilisateur;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.UtilisateurRepository;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Separation des sessions par role : pages publiques, acces administrateur,
 * espace personnel de l'enseignant et de l'etudiant (avec refus des autres
 * fiches et des pages d'administration).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SpaceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EnseignantRepository enseignantRepository;

    @Autowired
    private EtudiantRepository etudiantRepository;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Enseignant enseignantTest() {
        return enseignantRepository.findByEmail("prof.espace@iit.tn").orElseGet(() ->
                enseignantRepository.save(new Enseignant("Espace", "Prof", "prof.espace@iit.tn",
                        "+216 00 000 001", "Maitre", "Test")));
    }

    private Etudiant etudiantTest(String email, String numero) {
        return etudiantRepository.findByEmail(email).orElseGet(() ->
                etudiantRepository.save(new Etudiant("Espace", "Etudiant", email,
                        "+216 00 000 002", numero, "GL", "1ere annee")));
    }

    private void creerCompte(String email, Role role, Etudiant etudiant, Enseignant enseignant) {
        if (utilisateurRepository.findByEmail(email).isEmpty()) {
            utilisateurRepository.save(new Utilisateur(email,
                    passwordEncoder.encode("secret123"), role, etudiant, enseignant));
        }
    }

    @Test
    void lesPagesPubliquesSontAccessiblesSansAuthentification() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tous vos stages")))
                .andExpect(content().string(containsString("Se connecter")));
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Connexion")));
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Creer un compte")));
    }

    @Test
    @WithMockUser(username = "admin@iit.tn", roles = "ADMIN")
    void accueilRedirigeAdminVersLeTableauDeBord() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"));
    }

    @Test
    @WithMockUser(username = "prof.espace@iit.tn", roles = "ENSEIGNANT")
    void accueilRedirigeEnseignantVersSonEspace() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/enseignant/espace"));
    }

    @Test
    @WithMockUser(username = "etudiant.espace@iit.tn", roles = "ETUDIANT")
    void accueilRedirigeEtudiantVersSonEspace() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/etudiant/espace"));
    }

    @Test
    void unePageProtegeeRedirigeVersLaConnexion() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/login"));
    }

    @Test
    @WithMockUser(username = "admin@iit.tn", roles = "ADMIN")
    void administrateurAccedeAuTableauDeBordEtAuxEspaces() throws Exception {
        Enseignant enseignant = enseignantTest();

        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Espace administrateur")));

        mockMvc.perform(get("/enseignant/{id}", enseignant.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Etudiants affectes")));
    }

    @Test
    @WithMockUser(username = "prof.espace@iit.tn", roles = "ENSEIGNANT")
    void enseignantAccedeUniquementASonEspace() throws Exception {
        Enseignant enseignant = enseignantTest();
        creerCompte("prof.espace@iit.tn", Role.ENSEIGNANT, null, enseignant);

        mockMvc.perform(get("/enseignant/espace"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Etudiants affectes")));

        mockMvc.perform(get("/enseignant/validations"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Centre de validation")));

        mockMvc.perform(get("/admin"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "etudiant.espace@iit.tn", roles = "ETUDIANT")
    void etudiantEstRedirigEVersSaFicheEtNeVoitPasLesAutres() throws Exception {
        Etudiant etudiant = etudiantTest("etudiant.espace@iit.tn", "ETU-ESPACE-1");
        creerCompte("etudiant.espace@iit.tn", Role.ETUDIANT, etudiant, null);

        Etudiant autre = etudiantTest("autre.espace@iit.tn", "ETU-ESPACE-2");

        // Nouvel espace etudiant : tableau de bord rendu (plus de redirection).
        mockMvc.perform(get("/etudiant/espace"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Espace etudiant")));

        mockMvc.perform(get("/etudiants/{id}", etudiant.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Espace etudiant")));

        mockMvc.perform(get("/etudiants/{id}", autre.getId()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin"))
                .andExpect(status().isForbidden());
    }
}

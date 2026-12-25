package tn.iit.stages.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import tn.iit.stages.dto.InscriptionForm;
import tn.iit.stages.exception.BusinessException;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Role;
import tn.iit.stages.model.Utilisateur;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.UtilisateurRepository;
import tn.iit.stages.service.impl.UtilisateurServiceImpl;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InscriptionServiceTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @Mock
    private EtudiantRepository etudiantRepository;

    @Mock
    private EnseignantRepository enseignantRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UtilisateurServiceImpl utilisateurService;

    private InscriptionForm formulaireEtudiant() {
        InscriptionForm form = new InscriptionForm();
        form.setNom("Ben Ali");
        form.setPrenom("Sara");
        form.setEmail("Sara.BenAli@IIT.tn");
        form.setTelephone("+216 55 000 000");
        form.setMotDePasse("secret123");
        form.setConfirmation("secret123");
        form.setRole(Role.ETUDIANT);
        form.setNumeroEtudiant("ETU-100");
        form.setFiliere("GL");
        form.setNiveau("2eme annee");
        return form;
    }

    @Test
    void creeLaFicheEtudiantEtLeCompteEncode() {
        InscriptionForm form = formulaireEtudiant();

        when(utilisateurRepository.existsByEmail("sara.benali@iit.tn")).thenReturn(false);
        when(etudiantRepository.findByEmail("sara.benali@iit.tn")).thenReturn(Optional.empty());
        when(enseignantRepository.findByEmail("sara.benali@iit.tn")).thenReturn(Optional.empty());
        when(etudiantRepository.existsByNumeroEtudiant("ETU-100")).thenReturn(false);
        when(etudiantRepository.save(any(Etudiant.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(passwordEncoder.encode("secret123")).thenReturn("hash-bcrypt");
        when(utilisateurRepository.save(any(Utilisateur.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Utilisateur compte = utilisateurService.inscrire(form);

        assertThat(compte.getEmail()).isEqualTo("sara.benali@iit.tn");
        assertThat(compte.getRole()).isEqualTo(Role.ETUDIANT);
        assertThat(compte.getMotDePasse()).isEqualTo("hash-bcrypt");
        assertThat(compte.getEtudiant()).isNotNull();
        assertThat(compte.getEtudiant().getEmail()).isEqualTo("sara.benali@iit.tn");
        assertThat(compte.getEtudiant().getNumeroEtudiant()).isEqualTo("ETU-100");
    }

    @Test
    void refuseUnEmailDejaUtiliseParUnCompte() {
        when(utilisateurRepository.existsByEmail("sara.benali@iit.tn")).thenReturn(true);

        assertThatThrownBy(() -> utilisateurService.inscrire(formulaireEtudiant()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("deja utilise");

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void refuseLeRoleAdministrateurALInscription() {
        InscriptionForm form = formulaireEtudiant();
        form.setRole(Role.ADMIN);

        when(utilisateurRepository.existsByEmail("sara.benali@iit.tn")).thenReturn(false);
        when(etudiantRepository.findByEmail("sara.benali@iit.tn")).thenReturn(Optional.empty());
        when(enseignantRepository.findByEmail("sara.benali@iit.tn")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> utilisateurService.inscrire(form))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("invalide");
    }

    @Test
    void refuseUnEtudiantSansNumeroEtudiant() {
        InscriptionForm form = formulaireEtudiant();
        form.setNumeroEtudiant("   ");

        when(utilisateurRepository.existsByEmail("sara.benali@iit.tn")).thenReturn(false);
        when(etudiantRepository.findByEmail("sara.benali@iit.tn")).thenReturn(Optional.empty());
        when(enseignantRepository.findByEmail("sara.benali@iit.tn")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> utilisateurService.inscrire(form))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("numero etudiant");
    }
}

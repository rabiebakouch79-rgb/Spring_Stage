package tn.iit.stages.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.iit.stages.exception.BusinessException;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Utilisateur;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EtapeProgressionRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.ObservationRepository;
import tn.iit.stages.repository.UtilisateurRepository;
import tn.iit.stages.service.impl.EnseignantServiceImpl;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnseignantServiceTest {

    @Mock
    private EnseignantRepository enseignantRepository;

    @Mock
    private EtudiantRepository etudiantRepository;

    @Mock
    private ObservationRepository observationRepository;

    @Mock
    private EtapeProgressionRepository etapeRepository;

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @InjectMocks
    private EnseignantServiceImpl enseignantService;

    private Enseignant enseignant() {
        return new Enseignant("Zayani", "Mohamed", "m.zayani@iit.tn",
                "+216 98 000 000", "Maitre", "GL");
    }

    @Test
    void refuseLaSuppressionSiDesEtudiantsSontEncadres() {
        Enseignant enseignant = enseignant();
        when(enseignantRepository.findById(1L)).thenReturn(Optional.of(enseignant));
        when(etudiantRepository.existsByEncadrantId(1L)).thenReturn(true);

        assertThatThrownBy(() -> enseignantService.delete(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("encadre");

        verify(enseignantRepository, never()).delete(any(Enseignant.class));
    }

    @Test
    void refuseLaSuppressionSiDesObservationsExistent() {
        when(enseignantRepository.findById(1L)).thenReturn(Optional.of(enseignant()));
        when(etudiantRepository.existsByEncadrantId(1L)).thenReturn(false);
        when(observationRepository.existsByAuteurId(1L)).thenReturn(true);

        assertThatThrownBy(() -> enseignantService.delete(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("observations");
    }

    @Test
    void refuseLaSuppressionSiDesEtapesOntEteValidees() {
        when(enseignantRepository.findById(1L)).thenReturn(Optional.of(enseignant()));
        when(etudiantRepository.existsByEncadrantId(1L)).thenReturn(false);
        when(observationRepository.existsByAuteurId(1L)).thenReturn(false);
        when(etapeRepository.existsByValideeParId(1L)).thenReturn(true);

        assertThatThrownBy(() -> enseignantService.delete(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("etapes");
    }

    @Test
    void supprimeUnEnseignantSansDependance() {
        Enseignant enseignant = enseignant();
        when(enseignantRepository.findById(1L)).thenReturn(Optional.of(enseignant));
        when(etudiantRepository.existsByEncadrantId(1L)).thenReturn(false);
        when(observationRepository.existsByAuteurId(1L)).thenReturn(false);
        when(etapeRepository.existsByValideeParId(1L)).thenReturn(false);

        enseignantService.delete(1L);

        verify(enseignantRepository).delete(enseignant);
    }

    @Test
    void refuseUnEmailDejaUtiliseParUnEtudiant() {
        Etudiant etudiant = new Etudiant("Ben Ali", "Sara", "sara@iit.tn",
                "+216 55 000 000", "ETU-1", "GL", "3eme");
        when(enseignantRepository.findByEmail("sara@iit.tn")).thenReturn(Optional.empty());
        when(etudiantRepository.findByEmail("sara@iit.tn")).thenReturn(Optional.of(etudiant));

        Enseignant nouveau = new Enseignant("Test", "Prof", "SARA@iit.tn",
                "+216 00 000 000", "Maitre", "GL");

        assertThatThrownBy(() -> enseignantService.create(nouveau))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("etudiant");
    }

    @Test
    void refuseUnEmailDejaUtiliseParUnCompte() {
        when(enseignantRepository.findByEmail("admin@iit.tn")).thenReturn(Optional.empty());
        when(etudiantRepository.findByEmail("admin@iit.tn")).thenReturn(Optional.empty());
        when(utilisateurRepository.findByEmail("admin@iit.tn"))
                .thenReturn(Optional.of(new Utilisateur("admin@iit.tn", "hash",
                        tn.iit.stages.model.Role.ADMIN, null, null)));

        Enseignant nouveau = new Enseignant("Test", "Prof", "admin@iit.tn",
                "+216 00 000 000", "Maitre", "GL");

        assertThatThrownBy(() -> enseignantService.create(nouveau))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("compte");
    }
}

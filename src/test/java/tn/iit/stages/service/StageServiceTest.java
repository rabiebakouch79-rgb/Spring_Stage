package tn.iit.stages.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.iit.stages.exception.BusinessException;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Entreprise;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.StatutStage;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EntrepriseRepository;
import tn.iit.stages.repository.EtapeProgressionRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.impl.StageServiceImpl;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StageServiceTest {

    @Mock
    private StageRepository stageRepository;

    @Mock
    private EntrepriseRepository entrepriseRepository;

    @Mock
    private EtudiantRepository etudiantRepository;

    @Mock
    private EnseignantRepository enseignantRepository;

    @Mock
    private EtapeProgressionRepository etapeRepository;

    @InjectMocks
    private StageServiceImpl stageService;

    private Stage stageValide() {
        return new Stage("Sujet", "Description",
                LocalDate.of(2027, 1, 4), LocalDate.of(2027, 6, 30),
                StatutStage.EN_ATTENTE);
    }

    @Test
    void refuseUneDateDeFinAvantLaDateDeDebut() {
        Stage stage = new Stage("Sujet", "Description",
                LocalDate.of(2027, 6, 30), LocalDate.of(2027, 1, 4),
                StatutStage.EN_ATTENTE);

        assertThatThrownBy(() -> stageService.create(stage, 1L, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("date de fin");

        verifyNoInteractions(entrepriseRepository, etudiantRepository);
    }

    @Test
    void refuseUneEntrepriseAbsente() {
        assertThatThrownBy(() -> stageService.create(stageValide(), null, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("entreprise");

        verifyNoInteractions(etudiantRepository);
    }

    @Test
    void refuseUneEntrepriseInconnue() {
        when(entrepriseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> stageService.create(stageValide(), 99L, null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void refuseUnEtudiantDejaAffecteAUnAutreStage() {
        Stage nouveau = stageValide();
        Entreprise entreprise = new Entreprise("ACME", "IT", "Contact",
                "+216 70 000 000", "contact@acme.tn", "Tunis");
        Etudiant etudiant = new Etudiant("Ben Ali", "Sara", "sara@iit.tn",
                "+216 55 000 000", "ETU-9", "GL", "3eme");

        Stage autreStage = new Stage("Autre", "Description",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 1),
                StatutStage.EN_COURS);
        autreStage.setId(10L);

        when(entrepriseRepository.findById(1L)).thenReturn(Optional.of(entreprise));
        when(etudiantRepository.findById(2L)).thenReturn(Optional.of(etudiant));
        when(stageRepository.findFirstByEtudiantId(2L)).thenReturn(Optional.of(autreStage));

        assertThatThrownBy(() -> stageService.create(nouveau, 1L, 2L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("deja affecte");

        verify(stageRepository, never()).save(any(Stage.class));
    }

    @Test
    void creeLeStageEtAffecteLEtudiant() {
        Stage stage = stageValide();
        Entreprise entreprise = new Entreprise("ACME", "IT", "Contact",
                "+216 70 000 000", "contact@acme.tn", "Tunis");
        Etudiant etudiant = new Etudiant("Ben Ali", "Sara", "sara@iit.tn",
                "+216 55 000 000", "ETU-9", "GL", "3eme");

        when(entrepriseRepository.findById(1L)).thenReturn(Optional.of(entreprise));
        when(etudiantRepository.findById(2L)).thenReturn(Optional.of(etudiant));
        when(stageRepository.findFirstByEtudiantId(2L)).thenReturn(Optional.empty());
        when(stageRepository.save(stage)).thenReturn(stage);

        Stage resultat = stageService.create(stage, 1L, 2L);

        assertThat(resultat.getEntreprise()).isSameAs(entreprise);
        assertThat(resultat.getEtudiant()).isSameAs(etudiant);
        assertThat(etudiant.getStage()).isSameAs(stage);
        assertThat(resultat.getStatut()).isEqualTo(StatutStage.EN_ATTENTE);
    }

    @Test
    void refuseUnEtudiantInconnu() {
        Entreprise entreprise = new Entreprise("ACME", "IT", "Contact",
                "+216 70 000 000", "contact@acme.tn", "Tunis");
        when(entrepriseRepository.findById(1L)).thenReturn(Optional.of(entreprise));
        when(etudiantRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> stageService.create(stageValide(), 1L, 42L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

package tn.iit.stages.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.iit.stages.exception.BusinessException;
import tn.iit.stages.model.Entreprise;
import tn.iit.stages.repository.EntrepriseRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.impl.EntrepriseServiceImpl;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EntrepriseServiceTest {

    @Mock
    private EntrepriseRepository entrepriseRepository;

    @Mock
    private StageRepository stageRepository;

    @InjectMocks
    private EntrepriseServiceImpl entrepriseService;

    @Test
    void refuseLaSuppressionSiDesStagesSontAssocies() {
        Entreprise entreprise = new Entreprise("ACME", "IT", "Contact",
                "+216 70 000 000", "contact@acme.tn", "Tunis");
        when(entrepriseRepository.findById(1L)).thenReturn(Optional.of(entreprise));
        when(stageRepository.existsByEntrepriseId(1L)).thenReturn(true);

        assertThatThrownBy(() -> entrepriseService.delete(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("stages");

        verify(entrepriseRepository, never()).delete(any(Entreprise.class));
    }

    @Test
    void supprimeUneEntrepriseSansStage() {
        Entreprise entreprise = new Entreprise("ACME", "IT", "Contact",
                "+216 70 000 000", "contact@acme.tn", "Tunis");
        when(entrepriseRepository.findById(1L)).thenReturn(Optional.of(entreprise));
        when(stageRepository.existsByEntrepriseId(1L)).thenReturn(false);

        entrepriseService.delete(1L);

        verify(entrepriseRepository).delete(entreprise);
    }
}

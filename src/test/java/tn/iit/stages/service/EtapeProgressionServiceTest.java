package tn.iit.stages.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.iit.stages.exception.BusinessException;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.EtapeProgression;
import tn.iit.stages.model.StatutEtape;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EtapeProgressionRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.impl.EtapeProgressionServiceImpl;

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
class EtapeProgressionServiceTest {

    @Mock
    private EtapeProgressionRepository etapeRepository;

    @Mock
    private StageRepository stageRepository;

    @Mock
    private EnseignantRepository enseignantRepository;

    @InjectMocks
    private EtapeProgressionServiceImpl etapeService;

    @Test
    void validerRefuseSansEnseignant() {
        EtapeProgression etape = new EtapeProgression("Conception", "Desc", 1);
        etape.setId(1L);
        when(etapeRepository.findById(1L)).thenReturn(Optional.of(etape));

        assertThatThrownBy(() -> etapeService.valider(1L, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("enseignant");
    }

    @Test
    void validerMarqueLEtapeValidee() {
        EtapeProgression etape = new EtapeProgression("Conception", "Desc", 1);
        etape.setId(1L);
        Enseignant enseignant = new Enseignant("Zayani", "Mohamed", "m.zayani@iit.tn",
                "+216 98 000 000", "Maitre", "GL");
        enseignant.setId(2L);

        when(etapeRepository.findById(1L)).thenReturn(Optional.of(etape));
        when(enseignantRepository.findById(2L)).thenReturn(Optional.of(enseignant));
        when(etapeRepository.save(etape)).thenReturn(etape);

        EtapeProgression resultat = etapeService.valider(1L, 2L);

        assertThat(resultat.getStatut()).isEqualTo(StatutEtape.VALIDEE);
        assertThat(resultat.getDateValidation()).isEqualTo(LocalDate.now());
        assertThat(resultat.getValideePar()).isSameAs(enseignant);
    }

    @Test
    void validerUneEtapeDejaValideeNeChangeRien() {
        EtapeProgression etape = new EtapeProgression("Conception", "Desc", 1);
        etape.setId(1L);
        etape.setStatut(StatutEtape.VALIDEE);
        when(etapeRepository.findById(1L)).thenReturn(Optional.of(etape));

        EtapeProgression resultat = etapeService.valider(1L, null);

        assertThat(resultat).isSameAs(etape);
        verifyNoInteractions(enseignantRepository);
        verify(etapeRepository, never()).save(any(EtapeProgression.class));
    }

    @Test
    void validerUneEtapeInconnueLance404() {
        when(etapeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> etapeService.valider(99L, 1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void ajouterUneEtapeSurUnStageInconnuLance404() {
        when(stageRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> etapeService.add(99L, new EtapeProgression("X", "Y", 1)))
                .isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(etapeRepository);
    }
}

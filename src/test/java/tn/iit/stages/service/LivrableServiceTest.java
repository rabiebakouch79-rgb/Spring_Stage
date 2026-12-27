package tn.iit.stages.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.iit.stages.exception.BusinessException;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Livrable;
import tn.iit.stages.model.StatutLivrable;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.LivrableRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.impl.LivrableServiceImpl;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LivrableServiceTest {

    @Mock
    private LivrableRepository livrableRepository;
    @Mock
    private StageRepository stageRepository;
    @Mock
    private EnseignantRepository enseignantRepository;

    @InjectMocks
    private LivrableServiceImpl livrableService;

    private Livrable livrable() {
        Livrable livrable = new Livrable("Rapport", "https://example.com",
                "Version 1", LocalDate.of(2026, 3, 1));
        livrable.setId(5L);
        return livrable;
    }

    @Test
    void changerStatutEnregistreLaDecision() {
        Livrable livrable = livrable();
        Enseignant enseignant = new Enseignant("Zayani", "Mohamed", "z@iit.tn", "",
                "Maitre", "GL");
        enseignant.setId(2L);

        when(livrableRepository.findById(5L)).thenReturn(Optional.of(livrable));
        when(enseignantRepository.findById(2L)).thenReturn(Optional.of(enseignant));
        when(livrableRepository.save(any(Livrable.class))).thenAnswer(i -> i.getArgument(0));

        Livrable resultat = livrableService.changerStatut(5L, StatutLivrable.APPROUVE, 2L,
                "Travail conforme");

        assertThat(resultat.getStatut()).isEqualTo(StatutLivrable.APPROUVE);
        assertThat(resultat.getRevuPar()).isSameAs(enseignant);
        assertThat(resultat.getFeedback()).isEqualTo("Travail conforme");
        assertThat(resultat.getDateRevue()).isEqualTo(LocalDate.now());
    }

    @Test
    void refuseUneRevueSansEnseignant() {
        when(livrableRepository.findById(5L)).thenReturn(Optional.of(livrable()));

        assertThatThrownBy(() -> livrableService.changerStatut(5L, StatutLivrable.APPROUVE,
                null, "ok"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("enseignant");
    }

    @Test
    void refuseUnLivrableInconnu() {
        when(livrableRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> livrableService.changerStatut(99L, StatutLivrable.APPROUVE,
                2L, "ok"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

package tn.iit.stages.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.iit.stages.dto.StatistiquesDto;
import tn.iit.stages.dto.StatistiquesEnseignantDto;
import tn.iit.stages.dto.StatistiquesEtudiantDto;
import tn.iit.stages.model.DeclarationAvancement;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.EtapeProgression;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.StatutEtape;
import tn.iit.stages.model.StatutStage;
import tn.iit.stages.model.Stage;
import tn.iit.stages.repository.DeclarationAvancementRepository;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EntrepriseRepository;
import tn.iit.stages.repository.EtapeProgressionRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.impl.StatistiquesServiceImpl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Verifie les calculs statistiques (comptages, agregations, series) a partir
 * de donnees controlees, sans base de donnees.
 */
@ExtendWith(MockitoExtension.class)
class StatistiquesServiceTest {

    @Mock
    private EtudiantRepository etudiantRepository;
    @Mock
    private EnseignantRepository enseignantRepository;
    @Mock
    private EntrepriseRepository entrepriseRepository;
    @Mock
    private StageRepository stageRepository;
    @Mock
    private EtapeProgressionRepository etapeRepository;
    @Mock
    private DeclarationAvancementRepository declarationRepository;

    @InjectMocks
    private StatistiquesServiceImpl statistiquesService;

    private Stage stageAvecEtapes(String sujet, StatutStage statut, int validees, int total) {
        Stage stage = new Stage(sujet, "desc", LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 6, 1), statut);
        for (int i = 1; i <= total; i++) {
            EtapeProgression etape = new EtapeProgression("E" + i, "", i);
            etape.setStatut(i <= validees ? StatutEtape.VALIDEE : StatutEtape.A_FAIRE);
            stage.addEtape(etape);
        }
        return stage;
    }

    @Test
    void adminCalculeLesIndicateursEtSeries() {
        when(etudiantRepository.count()).thenReturn(6L);
        when(enseignantRepository.count()).thenReturn(3L);
        when(entrepriseRepository.count()).thenReturn(2L);
        when(stageRepository.count()).thenReturn(4L);
        when(etudiantRepository.countByEncadrantIsNull()).thenReturn(1L);
        when(etudiantRepository.countByStageIsNull()).thenReturn(2L);
        when(etapeRepository.count()).thenReturn(10L);
        when(etapeRepository.countByStatut(StatutEtape.VALIDEE)).thenReturn(6L);
        when(stageRepository.countByStatut(StatutStage.EN_COURS)).thenReturn(4L);
        when(stageRepository.countByStatut(StatutStage.EN_ATTENTE)).thenReturn(0L);
        when(stageRepository.countByStatut(StatutStage.TERMINE)).thenReturn(0L);
        when(stageRepository.countByStatut(StatutStage.VALIDE)).thenReturn(0L);
        when(stageRepository.countStagesParEntreprise())
                .thenReturn(List.<Object[]>of(new Object[]{"ACME", 2L}));
        when(etudiantRepository.countEtudiantsParEnseignant())
                .thenReturn(List.<Object[]>of(new Object[]{"Zayani", "Mohamed", 2L}));
        when(stageRepository.findAll())
                .thenReturn(List.of(stageAvecEtapes("S1", StatutStage.EN_COURS, 1, 2)));
        when(declarationRepository.progressionMoyenneParDate())
                .thenReturn(List.<Object[]>of(new Object[]{LocalDate.of(2026, 3, 1), 40.0}));

        Etudiant sansEncadrant = new Etudiant("X", "Y", "x@y.tn", "", "N1", "GL", "3");
        when(etudiantRepository.findAll()).thenReturn(List.of(sansEncadrant));

        StatistiquesDto stats = statistiquesService.admin();

        assertThat(stats.totalEtudiants()).isEqualTo(6);
        assertThat(stats.totalStages()).isEqualTo(4);
        assertThat(stats.stagesEnCours()).isEqualTo(4);
        assertThat(stats.etudiantsSansStage()).isEqualTo(2);
        assertThat(stats.tauxValidationEtapes()).isCloseTo(60.0, within(0.001));
        assertThat(stats.chargeEnseignants()).hasSize(1);
        assertThat(stats.chargeEnseignants().get(0).enseignant()).isEqualTo("Mohamed Zayani");
        // 1 etape validee sur 2 => 50% => tranche "26-50%"
        assertThat(stats.avancementParTranche().get("26-50%")).isEqualTo(1L);
        assertThat(stats.progressionDansLeTemps()).hasSize(1);
        assertThat(stats.etudiantsEnAttention()).hasSize(1);
        assertThat(stats.etudiantsEnAttention().get(0).raison()).contains("Sans encadrant");
    }

    @Test
    void enseignantNeVoitQueSesEtudiants() {
        Enseignant enseignant = new Enseignant("Zayani", "Mohamed", "z@iit.tn", "", "Maitre", "GL");
        enseignant.setId(7L);
        when(enseignantRepository.findById(7L)).thenReturn(Optional.of(enseignant));

        Etudiant avecStage = new Etudiant("Ben", "Ali", "a@iit.tn", "", "N1", "GL", "3");
        Stage stage = stageAvecEtapes("Sujet", StatutStage.EN_COURS, 0, 1);
        avecStage.setStage(stage);
        stage.setEtudiant(avecStage);

        Etudiant sansStage = new Etudiant("Sans", "Stage", "s@iit.tn", "", "N2", "GL", "2");

        when(etudiantRepository.findByEncadrantId(7L)).thenReturn(List.of(avecStage, sansStage));
        when(declarationRepository.progressionMoyenneParDatePourEncadrant(7L))
                .thenReturn(List.of());

        StatistiquesEnseignantDto stats = statistiquesService.enseignant(7L);

        assertThat(stats.enseignantId()).isEqualTo(7L);
        assertThat(stats.totalEtudiants()).isEqualTo(2);
        assertThat(stats.stagesEnCours()).isEqualTo(1);
        assertThat(stats.etudiantsSansStage()).isEqualTo(1);
        assertThat(stats.etapesAValider()).isEqualTo(1);
        assertThat(stats.etudiants()).hasSize(2);
        assertThat(stats.etudiantsEnAttention())
                .anyMatch(a -> a.raison().contains("Sans stage"));
    }

    @Test
    void etudiantRecoitUniquementSonHistorique() {
        Etudiant etudiant = new Etudiant("Ben Salah", "Ahmed", "ahmed@iit.tn", "", "N1", "GL", "3");
        etudiant.setId(3L);
        Stage stage = stageAvecEtapes("Mon sujet", StatutStage.EN_COURS, 1, 3);
        stage.addDeclaration(new DeclarationAvancement(LocalDate.of(2026, 2, 1), 30, "debut"));
        stage.addDeclaration(new DeclarationAvancement(LocalDate.of(2026, 3, 1), 60, "milieu"));
        etudiant.setStage(stage);
        stage.setEtudiant(etudiant);

        when(etudiantRepository.findById(3L)).thenReturn(Optional.of(etudiant));

        StatistiquesEtudiantDto stats = statistiquesService.etudiant(3L);

        assertThat(stats.aUnStage()).isTrue();
        assertThat(stats.historiqueAvancement()).hasSize(2);
        assertThat(stats.historiqueAvancement().get(1).pourcentage()).isEqualTo(60.0);
        assertThat(stats.dernierAvancementDeclare()).isEqualTo(60);
        assertThat(stats.etapesTotal()).isEqualTo(3);
        assertThat(stats.etapesValidees()).isEqualTo(1);
    }
}

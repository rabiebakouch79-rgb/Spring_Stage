package tn.iit.stages.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.dto.StatistiquesDto;
import tn.iit.stages.dto.StatistiquesEnseignantDto;
import tn.iit.stages.dto.StatistiquesEtudiantDto;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.model.DeclarationAvancement;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.EtapeProgression;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Observation;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.StatutEtape;
import tn.iit.stages.model.StatutStage;
import tn.iit.stages.model.Stage;
import tn.iit.stages.repository.DeclarationAvancementRepository;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EntrepriseRepository;
import tn.iit.stages.repository.EtapeProgressionRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.StatistiquesService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementation des statistiques. Lecture seule, agregation via les
 * repositories (comptages SQL) et calculs derives sur les collections deja
 * chargees pour les buckets d'avancement et la liste d'attention.
 */
@Service
@Transactional(readOnly = true)
public class StatistiquesServiceImpl implements StatistiquesService {

    private static final String[] TRANCHES = {"0-25%", "26-50%", "51-75%", "76-100%"};

    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final EntrepriseRepository entrepriseRepository;
    private final StageRepository stageRepository;
    private final EtapeProgressionRepository etapeRepository;
    private final DeclarationAvancementRepository declarationRepository;

    public StatistiquesServiceImpl(EtudiantRepository etudiantRepository,
                                   EnseignantRepository enseignantRepository,
                                   EntrepriseRepository entrepriseRepository,
                                   StageRepository stageRepository,
                                   EtapeProgressionRepository etapeRepository,
                                   DeclarationAvancementRepository declarationRepository) {
        this.etudiantRepository = etudiantRepository;
        this.enseignantRepository = enseignantRepository;
        this.entrepriseRepository = entrepriseRepository;
        this.stageRepository = stageRepository;
        this.etapeRepository = etapeRepository;
        this.declarationRepository = declarationRepository;
    }

    /* ===================== Administrateur ===================== */

    @Override
    public StatistiquesDto admin() {
        Map<String, Long> parStatut = new LinkedHashMap<>();
        for (StatutStage statut : StatutStage.values()) {
            parStatut.put(statut.getLabel(), stageRepository.countByStatut(statut));
        }

        List<StatistiquesDto.StageParEntreprise> parEntreprise = new ArrayList<>();
        for (Object[] ligne : stageRepository.countStagesParEntreprise()) {
            parEntreprise.add(new StatistiquesDto.StageParEntreprise(
                    (String) ligne[0], ((Number) ligne[1]).longValue()));
        }

        long totalEtapes = etapeRepository.count();
        long etapesValidees = etapeRepository.countByStatut(StatutEtape.VALIDEE);

        List<StatistiquesDto.ChargeEnseignant> charge = new ArrayList<>();
        for (Object[] ligne : etudiantRepository.countEtudiantsParEnseignant()) {
            String nom = (ligne[1] == null ? "" : ligne[1]) + " " + (ligne[0] == null ? "" : ligne[0]);
            charge.add(new StatistiquesDto.ChargeEnseignant(nom.trim(), ((Number) ligne[2]).longValue()));
        }

        List<Stage> stages = stageRepository.findAll();
        Map<String, Long> tranches = tranchesAvancement(stages);
        List<StatistiquesDto.EtudiantAttention> attention =
                etudiantsEnAttention(etudiantRepository.findAll());

        return new StatistiquesDto(
                etudiantRepository.count(),
                enseignantRepository.count(),
                entrepriseRepository.count(),
                stageRepository.count(),
                etudiantRepository.countByEncadrantIsNull(),
                totalEtapes,
                etapesValidees,
                parStatut,
                parEntreprise,
                stageRepository.countByStatut(StatutStage.EN_COURS),
                stageRepository.countByStatut(StatutStage.TERMINE),
                stageRepository.countByStatut(StatutStage.VALIDE),
                stageRepository.countByStatut(StatutStage.EN_ATTENTE),
                etudiantRepository.countByStageIsNull(),
                taux(etapesValidees, totalEtapes),
                charge,
                tranches,
                attention,
                serieProgressionAdmin());
    }

    /* ===================== Enseignant ===================== */

    @Override
    public StatistiquesEnseignantDto enseignant(Long enseignantId) {
        Enseignant enseignant = enseignantRepository.findById(enseignantId)
                .orElseThrow(() -> ResourceNotFoundException.of("Enseignant", enseignantId));

        List<Etudiant> etudiants = etudiantRepository.findByEncadrantId(enseignantId);

        Map<String, Long> parStatut = new LinkedHashMap<>();
        for (StatutStage statut : StatutStage.values()) {
            parStatut.put(statut.getLabel(), 0L);
        }

        long stagesEnCours = 0;
        long stagesTermines = 0;
        long sansStage = 0;
        long etapesAValider = 0;
        long reunionsTotal = 0;
        long avecStage = 0;
        long sommeAvancement = 0;

        List<StatistiquesEnseignantDto.EtudiantSuivi> suivis = new ArrayList<>();
        List<Stage> stagesDuPerimetre = new ArrayList<>();

        for (Etudiant e : etudiants) {
            Stage stage = e.getStage();
            Integer dernier = dernierAvancement(e);
            int avancement = stage == null ? 0 : stage.getAvancement();

            if (stage == null) {
                sansStage++;
            } else {
                avecStage++;
                sommeAvancement += avancement;
                stagesDuPerimetre.add(stage);
                parStatut.merge(stage.getStatut().getLabel(), 1L, Long::sum);
                if (stage.getStatut() == StatutStage.EN_COURS) {
                    stagesEnCours++;
                }
                if (stage.getStatut() == StatutStage.TERMINE) {
                    stagesTermines++;
                }
                reunionsTotal += stage.getReunions().size();
                for (EtapeProgression etape : stage.getEtapes()) {
                    if (etape.getStatut() != StatutEtape.VALIDEE) {
                        etapesAValider++;
                    }
                }
            }

            suivis.add(new StatistiquesEnseignantDto.EtudiantSuivi(
                    e.getId(), e.getNomComplet(), e.getFiliere(), e.getNiveau(),
                    stage != null,
                    stage == null ? null : stage.getSujet(),
                    stage == null || stage.getEntreprise() == null
                            ? null : stage.getEntreprise().getRaisonSociale(),
                    stage == null ? null : stage.getStatut().getLabel(),
                    avancement, dernier));
        }

        double avancementMoyen = avecStage == 0 ? 0.0 : arrondi((double) sommeAvancement / avecStage);

        return new StatistiquesEnseignantDto(
                enseignant.getId(),
                enseignant.getNomComplet(),
                etudiants.size(),
                stagesEnCours,
                stagesTermines,
                sansStage,
                etapesAValider,
                reunionsTotal,
                avancementMoyen,
                parStatut,
                tranchesAvancement(stagesDuPerimetre),
                serieProgression(declarationRepository
                        .progressionMoyenneParDatePourEncadrant(enseignantId)),
                etudiantsEnAttention(etudiants),
                suivis);
    }

    /* ===================== Etudiant ===================== */

    @Override
    public StatistiquesEtudiantDto etudiant(Long etudiantId) {
        Etudiant etudiant = etudiantRepository.findById(etudiantId)
                .orElseThrow(() -> ResourceNotFoundException.of("Etudiant", etudiantId));

        Stage stage = etudiant.getStage();
        String encadrant = etudiant.getEncadrant() == null
                ? null : etudiant.getEncadrant().getNomComplet();

        if (stage == null) {
            return new StatistiquesEtudiantDto(
                    etudiant.getId(), etudiant.getNomComplet(), false, null,
                    null, null, null, null, null, 0, dernierAvancement(etudiant), encadrant,
                    0, 0, 0, 0, 0, List.of(), List.of(), List.of(), List.of());
        }

        List<DeclarationAvancement> declarations = new ArrayList<>(stage.getDeclarations());
        declarations.sort(Comparator.comparing(DeclarationAvancement::getDateDeclaration,
                Comparator.nullsFirst(Comparator.naturalOrder())));
        List<StatistiquesDto.PointProgression> historique = new ArrayList<>();
        for (DeclarationAvancement d : declarations) {
            if (d.getDateDeclaration() != null) {
                historique.add(new StatistiquesDto.PointProgression(
                        d.getDateDeclaration().toString(), d.getPourcentage()));
            }
        }

        List<StatistiquesEtudiantDto.EtapeInfo> etapes = new ArrayList<>();
        long etapesValidees = 0;
        for (EtapeProgression e : stage.getEtapes()) {
            if (e.getStatut() == StatutEtape.VALIDEE) {
                etapesValidees++;
            }
            etapes.add(new StatistiquesEtudiantDto.EtapeInfo(
                    e.getTitre(), e.getOrdre(), e.getStatut().getLabel(),
                    e.getDateValidation() == null ? null : e.getDateValidation().toString()));
        }

        List<StatistiquesEtudiantDto.ReunionInfo> reunions = new ArrayList<>();
        for (Reunion r : stage.getReunions()) {
            reunions.add(new StatistiquesEtudiantDto.ReunionInfo(
                    r.getDateReunion() == null ? null : r.getDateReunion().toString(),
                    r.getHeure() == null ? null : r.getHeure().toString(),
                    r.getObjet(), r.getCompteRendu(), r.getLieu(), r.getLienVisio(),
                    r.getStatutLibelle()));
        }

        List<StatistiquesEtudiantDto.ObservationInfo> observations = new ArrayList<>();
        for (Observation o : stage.getObservations()) {
            observations.add(new StatistiquesEtudiantDto.ObservationInfo(
                    o.getDateObservation() == null ? null : o.getDateObservation().toString(),
                    o.getType().getLabel(), o.getContenu(),
                    o.getAuteur() == null ? null : o.getAuteur().getNomComplet()));
        }

        long livrables = stage.getLivrables().size();

        return new StatistiquesEtudiantDto(
                etudiant.getId(), etudiant.getNomComplet(), true, stage.getId(),
                stage.getSujet(),
                stage.getEntreprise() == null ? null : stage.getEntreprise().getRaisonSociale(),
                stage.getStatut().getLabel(),
                stage.getDateDebut() == null ? null : stage.getDateDebut().toString(),
                stage.getDateFin() == null ? null : stage.getDateFin().toString(),
                stage.getAvancement(), dernierAvancement(etudiant), encadrant,
                stage.getReunions().size(), livrables, stage.getObservations().size(),
                stage.getEtapes().size(), etapesValidees,
                historique, etapes, reunions, observations);
    }

    /* ===================== Helpers ===================== */

    private Integer dernierAvancement(Etudiant e) {
        Stage stage = e.getStage();
        if (stage == null || stage.getDeclarations().isEmpty()) {
            return null;
        }
        return stage.getDeclarations().stream()
                .filter(d -> d.getDateDeclaration() != null)
                .max(Comparator.comparing(DeclarationAvancement::getDateDeclaration))
                .map(DeclarationAvancement::getPourcentage)
                .orElse(null);
    }

    private Map<String, Long> tranchesAvancement(List<Stage> stages) {
        Map<String, Long> tranches = new LinkedHashMap<>();
        for (String t : TRANCHES) {
            tranches.put(t, 0L);
        }
        for (Stage stage : stages) {
            tranches.merge(tranche(stage.getAvancement()), 1L, Long::sum);
        }
        return tranches;
    }

    private String tranche(int avancement) {
        if (avancement <= 25) {
            return TRANCHES[0];
        }
        if (avancement <= 50) {
            return TRANCHES[1];
        }
        if (avancement <= 75) {
            return TRANCHES[2];
        }
        return TRANCHES[3];
    }

    /**
     * Un etudiant "en attention" est un etudiant sans encadrant, sans stage, ou
     * dont le stage en cours avance lentement (moins de 50 % des etapes
     * validees). Une seule entree par etudiant, raisons eventuellement combinees.
     */
    private List<StatistiquesDto.EtudiantAttention> etudiantsEnAttention(List<Etudiant> etudiants) {
        List<StatistiquesDto.EtudiantAttention> resultat = new ArrayList<>();
        for (Etudiant e : etudiants) {
            List<String> raisons = new ArrayList<>();
            if (e.getEncadrant() == null) {
                raisons.add("Sans encadrant");
            }
            Stage stage = e.getStage();
            if (stage == null) {
                raisons.add("Sans stage");
            } else if (stage.getStatut() == StatutStage.EN_COURS && stage.getAvancement() < 50) {
                raisons.add("Avancement faible (" + stage.getAvancement() + "%)");
            }
            if (!raisons.isEmpty()) {
                resultat.add(new StatistiquesDto.EtudiantAttention(
                        e.getId(), e.getNomComplet(), String.join(", ", raisons)));
            }
        }
        return resultat;
    }

    private List<StatistiquesDto.PointProgression> serieProgressionAdmin() {
        return serieProgression(declarationRepository.progressionMoyenneParDate());
    }

    private List<StatistiquesDto.PointProgression> serieProgression(List<Object[]> lignes) {
        List<StatistiquesDto.PointProgression> serie = new ArrayList<>();
        for (Object[] ligne : lignes) {
            if (ligne[0] == null) {
                continue;
            }
            double valeur = ligne[1] == null ? 0.0 : arrondi(((Number) ligne[1]).doubleValue());
            serie.add(new StatistiquesDto.PointProgression(ligne[0].toString(), valeur));
        }
        return serie;
    }

    private double taux(long partie, long total) {
        return total == 0 ? 0.0 : arrondi(100.0 * partie / total);
    }

    private double arrondi(double valeur) {
        return Math.round(valeur * 10.0) / 10.0;
    }
}

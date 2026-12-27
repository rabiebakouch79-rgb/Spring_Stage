package tn.iit.stages.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.StatutReunion;
import tn.iit.stages.repository.ReunionRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.ReunionService;

import java.util.List;

@Service
@Transactional
public class ReunionServiceImpl implements ReunionService {

    private final ReunionRepository reunionRepository;
    private final StageRepository stageRepository;

    public ReunionServiceImpl(ReunionRepository reunionRepository, StageRepository stageRepository) {
        this.reunionRepository = reunionRepository;
        this.stageRepository = stageRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reunion> findByStage(Long stageId) {
        return reunionRepository.findByStageIdOrderByDateReunionDesc(stageId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reunion> findByEncadrant(Long enseignantId) {
        return reunionRepository.findByStage_Etudiant_Encadrant_IdOrderByDateReunionDesc(enseignantId);
    }

    @Override
    @Transactional(readOnly = true)
    public Reunion getById(Long id) {
        return reunionRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Reunion", id));
    }

    @Override
    public Reunion add(Long stageId, Reunion reunion) {
        Stage stage = stageRepository.findById(stageId)
                .orElseThrow(() -> ResourceNotFoundException.of("Stage", stageId));
        if (reunion.getStatut() == null) {
            reunion.setStatut(StatutReunion.PLANIFIEE);
        }
        stage.addReunion(reunion);
        return reunionRepository.save(reunion);
    }

    @Override
    public Reunion update(Long id, Reunion donnees) {
        Reunion existante = getById(id);
        existante.setDateReunion(donnees.getDateReunion());
        existante.setHeure(donnees.getHeure());
        existante.setObjet(donnees.getObjet());
        existante.setCompteRendu(donnees.getCompteRendu());
        existante.setLieu(donnees.getLieu());
        existante.setLienVisio(donnees.getLienVisio());
        if (donnees.getStatut() != null) {
            existante.setStatut(donnees.getStatut());
        }
        return reunionRepository.save(existante);
    }

    @Override
    public Reunion annuler(Long id) {
        Reunion reunion = getById(id);
        reunion.setStatut(StatutReunion.ANNULEE);
        return reunionRepository.save(reunion);
    }

    @Override
    public Reunion marquerRealisee(Long id) {
        Reunion reunion = getById(id);
        reunion.setStatut(StatutReunion.REALISEE);
        return reunionRepository.save(reunion);
    }

    @Override
    public void delete(Long id) {
        Reunion reunion = getById(id);
        reunionRepository.delete(reunion);
    }
}

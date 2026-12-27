package tn.iit.stages.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.exception.BusinessException;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Livrable;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.StatutLivrable;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.LivrableRepository;
import tn.iit.stages.repository.StageRepository;
import tn.iit.stages.service.LivrableService;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class LivrableServiceImpl implements LivrableService {

    private final LivrableRepository livrableRepository;
    private final StageRepository stageRepository;
    private final EnseignantRepository enseignantRepository;

    public LivrableServiceImpl(LivrableRepository livrableRepository,
                               StageRepository stageRepository,
                               EnseignantRepository enseignantRepository) {
        this.livrableRepository = livrableRepository;
        this.stageRepository = stageRepository;
        this.enseignantRepository = enseignantRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Livrable> findByStage(Long stageId) {
        return livrableRepository.findByStageIdOrderByDateDepotDesc(stageId);
    }

    @Override
    @Transactional(readOnly = true)
    public Livrable getById(Long id) {
        return livrableRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Livrable", id));
    }

    @Override
    public Livrable add(Long stageId, Livrable livrable) {
        Stage stage = stageRepository.findById(stageId)
                .orElseThrow(() -> ResourceNotFoundException.of("Stage", stageId));
        if (livrable.getDateDepot() == null) {
            livrable.setDateDepot(LocalDate.now());
        }
        if (livrable.getStatut() == null) {
            livrable.setStatut(StatutLivrable.SOUMIS);
        }
        stage.addLivrable(livrable);
        return livrableRepository.save(livrable);
    }

    @Override
    public Livrable changerStatut(Long livrableId, StatutLivrable statut,
                                  Long enseignantId, String feedback) {
        Livrable livrable = getById(livrableId);
        if (statut == null) {
            throw new BusinessException("Le statut de revue est obligatoire.");
        }
        if (enseignantId == null) {
            throw new BusinessException(
                    "Un enseignant est necessaire pour revoir un livrable.");
        }
        Enseignant enseignant = enseignantRepository.findById(enseignantId)
                .orElseThrow(() -> ResourceNotFoundException.of("Enseignant", enseignantId));
        livrable.setStatut(statut);
        livrable.setRevuPar(enseignant);
        livrable.setDateRevue(LocalDate.now());
        livrable.setFeedback(feedback);
        return livrableRepository.save(livrable);
    }

    @Override
    public void delete(Long id) {
        Livrable livrable = getById(id);
        livrableRepository.delete(livrable);
    }
}

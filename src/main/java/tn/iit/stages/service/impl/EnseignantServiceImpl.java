package tn.iit.stages.service.impl;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.exception.BusinessException;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EtapeProgressionRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.ObservationRepository;
import tn.iit.stages.repository.UtilisateurRepository;
import tn.iit.stages.service.EnseignantService;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class EnseignantServiceImpl implements EnseignantService {

    private final EnseignantRepository enseignantRepository;
    private final EtudiantRepository etudiantRepository;
    private final ObservationRepository observationRepository;
    private final EtapeProgressionRepository etapeRepository;
    private final UtilisateurRepository utilisateurRepository;

    public EnseignantServiceImpl(EnseignantRepository enseignantRepository,
                                 EtudiantRepository etudiantRepository,
                                 ObservationRepository observationRepository,
                                 EtapeProgressionRepository etapeRepository,
                                 UtilisateurRepository utilisateurRepository) {
        this.enseignantRepository = enseignantRepository;
        this.etudiantRepository = etudiantRepository;
        this.observationRepository = observationRepository;
        this.etapeRepository = etapeRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Enseignant> findAll() {
        return enseignantRepository.findAll(
                Sort.by(Sort.Order.asc("nom"), Sort.Order.asc("prenom")));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Enseignant> rechercher(String motCle) {
        if (motCle == null || motCle.isBlank()) {
            return findAll();
        }
        String mc = motCle.trim();
        return enseignantRepository
                .findByNomContainingIgnoreCaseOrPrenomContainingIgnoreCaseOrSpecialiteContainingIgnoreCase(
                        mc, mc, mc);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Enseignant> findById(Long id) {
        return enseignantRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Enseignant getById(Long id) {
        return enseignantRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Enseignant", id));
    }

    @Override
    public Enseignant create(Enseignant enseignant) {
        String email = normaliser(enseignant.getEmail());
        verifierEmailDisponible(email, null);
        enseignant.setEmail(email);
        return enseignantRepository.save(enseignant);
    }

    @Override
    public Enseignant update(Long id, Enseignant donnees) {
        Enseignant existant = getById(id);
        String email = normaliser(donnees.getEmail());
        verifierEmailDisponible(email, id);
        existant.setNom(donnees.getNom());
        existant.setPrenom(donnees.getPrenom());
        existant.setEmail(email);
        existant.setTelephone(donnees.getTelephone());
        existant.setGrade(donnees.getGrade());
        existant.setSpecialite(donnees.getSpecialite());
        Enseignant enregistre = enseignantRepository.save(existant);
        synchroniserCompte(enregistre.getId(), email);
        return enregistre;
    }

    @Override
    public void delete(Long id) {
        Enseignant enseignant = getById(id);
        if (etudiantRepository.existsByEncadrantId(id)) {
            throw new BusinessException(
                    "Suppression impossible : cet enseignant encadre encore des etudiants.");
        }
        if (observationRepository.existsByAuteurId(id)) {
            throw new BusinessException(
                    "Suppression impossible : cet enseignant a redige des observations.");
        }
        if (etapeRepository.existsByValideeParId(id)) {
            throw new BusinessException(
                    "Suppression impossible : cet enseignant a valide des etapes.");
        }
        enseignantRepository.delete(enseignant);
    }

    /* ----------------------- helpers prives ----------------------- */

    private void verifierEmailDisponible(String email, Long idIgnore) {
        enseignantRepository.findByEmail(email).ifPresent(autre -> {
            if (idIgnore == null || !autre.getId().equals(idIgnore)) {
                throw new BusinessException("Cet email est deja utilise par un enseignant.");
            }
        });
        if (etudiantRepository.findByEmail(email).isPresent()) {
            throw new BusinessException("Cet email est deja utilise par un etudiant.");
        }
        utilisateurRepository.findByEmail(email).ifPresent(compte -> {
            boolean memeProfil = idIgnore != null && compte.getEnseignant() != null
                    && idIgnore.equals(compte.getEnseignant().getId());
            if (!memeProfil) {
                throw new BusinessException("Cet email est deja utilise par un compte utilisateur.");
            }
        });
    }

    private void synchroniserCompte(Long enseignantId, String email) {
        utilisateurRepository.findByEnseignantId(enseignantId).ifPresent(compte -> {
            if (!email.equals(compte.getEmail())) {
                compte.setEmail(email);
                utilisateurRepository.save(compte);
            }
        });
    }

    private String normaliser(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }
}

package tn.iit.stages.service.impl;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.dto.InscriptionForm;
import tn.iit.stages.exception.BusinessException;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Role;
import tn.iit.stages.model.Utilisateur;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.UtilisateurRepository;
import tn.iit.stages.service.UtilisateurService;

import java.util.Optional;

@Service
@Transactional
public class UtilisateurServiceImpl implements UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final PasswordEncoder passwordEncoder;

    public UtilisateurServiceImpl(UtilisateurRepository utilisateurRepository,
                                  EtudiantRepository etudiantRepository,
                                  EnseignantRepository enseignantRepository,
                                  PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.etudiantRepository = etudiantRepository;
        this.enseignantRepository = enseignantRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Utilisateur> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return utilisateurRepository.findByEmail(normaliser(email));
    }

    @Override
    public Utilisateur inscrire(InscriptionForm form) {
        String email = normaliser(form.getEmail());
        verifierEmailDisponible(email);

        if (form.getRole() == null || form.getRole() == Role.ADMIN) {
            throw new BusinessException("Le role choisi pour l'inscription est invalide.");
        }

        Etudiant etudiant = null;
        Enseignant enseignant = null;

        if (form.getRole() == Role.ETUDIANT) {
            String numero = obligatoire(form.getNumeroEtudiant(), "Le numero etudiant est obligatoire.");
            if (etudiantRepository.existsByNumeroEtudiant(numero)) {
                throw new BusinessException("Ce numero etudiant est deja utilise.");
            }
            etudiant = etudiantRepository.save(new Etudiant(
                    form.getNom().trim(), form.getPrenom().trim(), email,
                    form.getTelephone(), numero, form.getFiliere(), form.getNiveau()));
        } else {
            enseignant = enseignantRepository.save(new Enseignant(
                    form.getNom().trim(), form.getPrenom().trim(), email,
                    form.getTelephone(), form.getGrade(), form.getSpecialite()));
        }

        Utilisateur utilisateur = new Utilisateur(
                email,
                passwordEncoder.encode(form.getMotDePasse()),
                form.getRole(),
                etudiant,
                enseignant);
        return utilisateurRepository.save(utilisateur);
    }

    private void verifierEmailDisponible(String email) {
        if (utilisateurRepository.existsByEmail(email)) {
            throw new BusinessException("Cet email est deja utilise par un compte.");
        }
        if (etudiantRepository.findByEmail(email).isPresent()
                || enseignantRepository.findByEmail(email).isPresent()) {
            throw new BusinessException(
                    "Cet email correspond deja a une fiche etudiante ou enseignante.");
        }
    }

    private String normaliser(String email) {
        return obligatoire(email, "L'email est obligatoire.").toLowerCase();
    }

    private String obligatoire(String valeur, String message) {
        if (valeur == null || valeur.isBlank()) {
            throw new BusinessException(message);
        }
        return valeur.trim();
    }
}

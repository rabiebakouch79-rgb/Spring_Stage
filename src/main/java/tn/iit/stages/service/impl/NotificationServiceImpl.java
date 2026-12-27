package tn.iit.stages.service.impl;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.model.Notification;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.NotificationRepository;
import tn.iit.stages.service.NotificationService;

import java.util.List;

@Service
@Transactional
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   EtudiantRepository etudiantRepository,
                                   EnseignantRepository enseignantRepository) {
        this.notificationRepository = notificationRepository;
        this.etudiantRepository = etudiantRepository;
        this.enseignantRepository = enseignantRepository;
    }

    @Override
    public void notifier(String destinataireEmail, String type, String titre,
                         String message, String lien) {
        if (destinataireEmail == null || destinataireEmail.isBlank()) {
            return;
        }
        notificationRepository.save(new Notification(destinataireEmail.trim().toLowerCase(),
                type, titre, message, lien));
    }

    @Override
    public void notifierEtudiant(Long etudiantId, String type, String titre,
                                 String message, String lien) {
        if (etudiantId == null) {
            return;
        }
        etudiantRepository.findById(etudiantId)
                .ifPresent(e -> notifier(e.getEmail(), type, titre, message, lien));
    }

    @Override
    public void notifierEnseignant(Long enseignantId, String type, String titre,
                                   String message, String lien) {
        if (enseignantId == null) {
            return;
        }
        enseignantRepository.findById(enseignantId)
                .ifPresent(e -> notifier(e.getEmail(), type, titre, message, lien));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> pourEmail(String email) {
        return notificationRepository
                .findTop100ByDestinataireEmailOrderByDateCreationDesc(normaliser(email));
    }

    @Override
    @Transactional(readOnly = true)
    public long nonLues(String email) {
        return notificationRepository.countByDestinataireEmailAndLuFalse(normaliser(email));
    }

    @Override
    public void marquerLu(Long notificationId, String email) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new AccessDeniedException("Notification introuvable."));
        if (!notification.getDestinataireEmail().equalsIgnoreCase(normaliser(email))) {
            throw new AccessDeniedException("Cette notification ne vous appartient pas.");
        }
        notification.setLu(true);
        notificationRepository.save(notification);
    }

    @Override
    public void marquerToutLu(String email) {
        notificationRepository.marquerToutLu(normaliser(email));
    }

    private String normaliser(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}

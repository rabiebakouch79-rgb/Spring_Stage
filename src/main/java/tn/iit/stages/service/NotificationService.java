package tn.iit.stages.service;

import tn.iit.stages.model.Notification;

import java.util.List;

/**
 * Notifications applicatives generees par de vrais evenements metier. Chaque
 * utilisateur ne voit et ne marque que ses propres notifications.
 */
public interface NotificationService {

    void notifier(String destinataireEmail, String type, String titre,
                  String message, String lien);

    void notifierEtudiant(Long etudiantId, String type, String titre,
                          String message, String lien);

    void notifierEnseignant(Long enseignantId, String type, String titre,
                            String message, String lien);

    List<Notification> pourEmail(String email);

    long nonLues(String email);

    void marquerLu(Long notificationId, String email);

    void marquerToutLu(String email);
}

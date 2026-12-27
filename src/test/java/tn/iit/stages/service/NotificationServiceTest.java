package tn.iit.stages.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Notification;
import tn.iit.stages.repository.EnseignantRepository;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.NotificationRepository;
import tn.iit.stages.service.impl.NotificationServiceImpl;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private EtudiantRepository etudiantRepository;
    @Mock
    private EnseignantRepository enseignantRepository;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    @Test
    void notifierNormaliseLEmail() {
        notificationService.notifier("  Etu@IIT.tn ", "OBSERVATION", "Titre", "Message", "/l");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification n = captor.getValue();
        assertThat(n.getDestinataireEmail()).isEqualTo("etu@iit.tn");
        assertThat(n.getType()).isEqualTo("OBSERVATION");
        assertThat(n.isLu()).isFalse();
    }

    @Test
    void notifierEtudiantResoutLEmailDeLaFiche() {
        Etudiant etudiant = new Etudiant("Ben", "Ali", "Ali@IIT.tn", "", "N1", "GL", "3");
        etudiant.setId(3L);
        when(etudiantRepository.findById(3L)).thenReturn(Optional.of(etudiant));

        notificationService.notifierEtudiant(3L, "REUNION", "Titre", "Message", "/l");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getDestinataireEmail()).isEqualTo("ali@iit.tn");
    }

    @Test
    void marquerLuRefuseUnAutreDestinataire() {
        Notification n = new Notification("owner@iit.tn", "X", "t", "m", null);
        n.setId(1L);
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(n));

        assertThatThrownBy(() -> notificationService.marquerLu(1L, "autre@iit.tn"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void marquerToutLuDelegueAuRepository() {
        notificationService.marquerToutLu("Owner@IIT.tn");
        verify(notificationRepository).marquerToutLu("owner@iit.tn");
    }
}

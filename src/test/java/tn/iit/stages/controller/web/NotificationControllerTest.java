package tn.iit.stages.controller.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.stages.model.Notification;
import tn.iit.stages.repository.NotificationRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Boite de notifications : chaque utilisateur ne voit et ne marque que ses
 * propres notifications.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    @WithMockUser(username = "notif.owner@iit.tn")
    void afficheUniquementSesPropresNotifications() throws Exception {
        String propre = "Propre " + System.currentTimeMillis();
        String autre = "Autre " + System.currentTimeMillis();
        Notification n1 = notificationRepository.save(new Notification(
                "notif.owner@iit.tn", "OBSERVATION", propre, "msg", "/etudiant/observations"));
        Notification n2 = notificationRepository.save(new Notification(
                "notif.other@iit.tn", "OBSERVATION", autre, "msg", null));

        try {
            mockMvc.perform(get("/notifications"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString(propre)))
                    .andExpect(content().string(not(containsString(autre))));
        } finally {
            notificationRepository.deleteById(n1.getId());
            notificationRepository.deleteById(n2.getId());
        }
    }

    @Test
    @WithMockUser(username = "notif.owner@iit.tn")
    void marqueUneNotificationCommeLue() throws Exception {
        Notification n = notificationRepository.save(new Notification(
                "notif.owner@iit.tn", "REUNION", "A lire", "msg", null));
        try {
            mockMvc.perform(post("/notifications/{id}/read", n.getId()).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/notifications"));
            assertThat(notificationRepository.findById(n.getId()).orElseThrow().isLu()).isTrue();
        } finally {
            notificationRepository.deleteById(n.getId());
        }
    }

    @Test
    void anonymeRedirigeVersLaConnexion() throws Exception {
        mockMvc.perform(get("/notifications"))
                .andExpect(status().is3xxRedirection());
    }
}

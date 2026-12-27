package tn.iit.stages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.model.Notification;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop100ByDestinataireEmailOrderByDateCreationDesc(String email);

    long countByDestinataireEmailAndLuFalse(String email);

    @Modifying
    @Query("update Notification n set n.lu = true "
            + "where n.destinataireEmail = :email and n.lu = false")
    int marquerToutLu(@Param("email") String email);
}

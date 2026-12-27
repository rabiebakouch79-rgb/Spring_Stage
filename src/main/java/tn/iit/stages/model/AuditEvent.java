package tn.iit.stages.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Evenement d'audit persistant (creation uniquement, jamais modifie). Trace les
 * operations importantes du domaine avec l'auteur, l'action, l'entite affectee
 * et l'horodatage. Lecture reservee a l'administrateur.
 */
@Entity
@Table(name = "audit_event")
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime horodatage = LocalDateTime.now();

    @Column(length = 120)
    private String utilisateurEmail;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(length = 60)
    private String entite;

    private Long entiteId;

    @Column(length = 500)
    private String description;

    public AuditEvent() {
    }

    public AuditEvent(String utilisateurEmail, String action, String entite,
                      Long entiteId, String description) {
        this.utilisateurEmail = utilisateurEmail;
        this.action = action;
        this.entite = entite;
        this.entiteId = entiteId;
        this.description = description;
        this.horodatage = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getHorodatage() {
        return horodatage;
    }

    public void setHorodatage(LocalDateTime horodatage) {
        this.horodatage = horodatage;
    }

    public String getUtilisateurEmail() {
        return utilisateurEmail;
    }

    public void setUtilisateurEmail(String utilisateurEmail) {
        this.utilisateurEmail = utilisateurEmail;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getEntite() {
        return entite;
    }

    public void setEntite(String entite) {
        this.entite = entite;
    }

    public Long getEntiteId() {
        return entiteId;
    }

    public void setEntiteId(Long entiteId) {
        this.entiteId = entiteId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}

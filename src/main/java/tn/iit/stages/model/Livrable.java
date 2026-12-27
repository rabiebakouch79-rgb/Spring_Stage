package tn.iit.stages.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Livrable depose par l'etudiant (lien vers un depot Git, un document, etc.).
 * Le livrable suit un cycle de revue par l'encadrant : statut, relecteur,
 * date de revue et commentaire.
 */
@Entity
public class Livrable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 120)
    @Column(nullable = false, length = 120)
    private String titre;

    @Size(max = 500)
    @Column(length = 500)
    private String url;

    @Size(max = 1000)
    @Column(length = 1000)
    private String description;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dateDepot;

    /** Etat de revue du livrable. Nullable en base pour les lignes historiques. */
    @Enumerated(EnumType.STRING)
    @Column(name = "statut_livrable", length = 30)
    private StatutLivrable statut = StatutLivrable.SOUMIS;

    @ManyToOne
    @JoinColumn(name = "revu_par_id")
    private Enseignant revuPar;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dateRevue;

    @Size(max = 1000)
    @Column(length = 1000)
    private String feedback;

    @ManyToOne(optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private Stage stage;

    public Livrable() {
    }

    public Livrable(String titre, String url, String description, LocalDate dateDepot) {
        this.titre = titre;
        this.url = url;
        this.description = description;
        this.dateDepot = dateDepot;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getDateDepot() {
        return dateDepot;
    }

    public void setDateDepot(LocalDate dateDepot) {
        this.dateDepot = dateDepot;
    }

    public StatutLivrable getStatut() {
        return statut;
    }

    public void setStatut(StatutLivrable statut) {
        this.statut = statut;
    }

    /** Libelle robuste (gere les lignes historiques ou le statut est null). */
    public String getStatutLibelle() {
        StatutLivrable courant = statut == null ? StatutLivrable.SOUMIS : statut;
        return courant.getLabel();
    }

    public boolean isApprouve() {
        return statut == StatutLivrable.APPROUVE;
    }

    public Enseignant getRevuPar() {
        return revuPar;
    }

    public void setRevuPar(Enseignant revuPar) {
        this.revuPar = revuPar;
    }

    public LocalDate getDateRevue() {
        return dateRevue;
    }

    public void setDateRevue(LocalDate dateRevue) {
        this.dateRevue = dateRevue;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }

    public Stage getStage() {
        return stage;
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }
}

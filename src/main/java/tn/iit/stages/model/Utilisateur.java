package tn.iit.stages.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.io.Serializable;

/**
 * Compte de connexion (authentification). L'email sert d'identifiant de
 * connexion et le mot de passe est stocke encode (BCrypt). Un compte
 * ETUDIANT est relie a une fiche Etudiant, un compte ENSEIGNANT a une fiche
 * Enseignant ; le compte ADMIN n'est lie a aucune fiche.
 */
@Entity
@Table(name = "utilisateurs")
public class Utilisateur implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false, length = 100)
    private String motDePasse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private boolean actif = true;

    @OneToOne
    private Etudiant etudiant;

    @OneToOne
    private Enseignant enseignant;

    public Utilisateur() {
    }

    public Utilisateur(String email, String motDePasse, Role role,
                       Etudiant etudiant, Enseignant enseignant) {
        this.email = email;
        this.motDePasse = motDePasse;
        this.role = role;
        this.etudiant = etudiant;
        this.enseignant = enseignant;
        this.actif = true;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public Etudiant getEtudiant() {
        return etudiant;
    }

    public void setEtudiant(Etudiant etudiant) {
        this.etudiant = etudiant;
    }

    public Enseignant getEnseignant() {
        return enseignant;
    }

    public void setEnseignant(Enseignant enseignant) {
        this.enseignant = enseignant;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public String getNomComplet() {
        if (etudiant != null) {
            return etudiant.getNomComplet();
        }
        if (enseignant != null) {
            return enseignant.getNomComplet();
        }
        return email;
    }
}

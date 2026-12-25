package tn.iit.stages.model;

/**
 * Role applicatif d'un compte utilisateur.
 */
public enum Role {

    ADMIN("Administrateur"),
    ENSEIGNANT("Enseignant"),
    ETUDIANT("Etudiant");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

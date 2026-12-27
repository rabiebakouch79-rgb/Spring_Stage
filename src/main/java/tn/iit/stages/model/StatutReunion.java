package tn.iit.stages.model;

/**
 * Etat d'une reunion de suivi.
 */
public enum StatutReunion {

    PLANIFIEE("Planifiee"),
    REALISEE("Realisee"),
    ANNULEE("Annulee");

    private final String label;

    StatutReunion(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

package tn.iit.stages.model;

/**
 * Cycle de vie d'un livrable soumis par l'etudiant et revu par l'encadrant.
 *
 * <pre>
 * SOUMIS -&gt; EN_REVUE -&gt; APPROUVE
 *                    \-&gt; CORRECTIONS_DEMANDEES -&gt; (resoumission) SOUMIS
 * </pre>
 */
public enum StatutLivrable {

    SOUMIS("Soumis"),
    EN_REVUE("En revue"),
    APPROUVE("Approuve"),
    CORRECTIONS_DEMANDEES("Corrections demandees");

    private final String label;

    StatutLivrable(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

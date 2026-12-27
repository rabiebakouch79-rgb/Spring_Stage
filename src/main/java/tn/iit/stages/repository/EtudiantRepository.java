package tn.iit.stages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.iit.stages.model.Etudiant;

import java.util.List;
import java.util.Optional;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

    List<Etudiant> findByEncadrantId(Long enseignantId);

    boolean existsByEncadrantId(Long enseignantId);

    Optional<Etudiant> findByEmail(String email);

    boolean existsByNumeroEtudiant(String numeroEtudiant);

    /**
     * Recherche multi-criteres derivee du nom de la methode
     * (nom, prenom ou numero etudiant).
     */
    List<Etudiant> findByNomContainingIgnoreCaseOrPrenomContainingIgnoreCaseOrNumeroEtudiantContainingIgnoreCase(
            String nom, String prenom, String numeroEtudiant);

    long countByEncadrantIsNull();

    long countByStageIsNull();

    long countByEncadrantId(Long enseignantId);

    List<Etudiant> findByEncadrantIsNullOrderByNomAsc();

    /**
     * Charge par identifiant d'enseignant : {enseignantId, nombre}. Agregation
     * en base (pas de chargement complet de la table en memoire).
     */
    @Query("select e.encadrant.id, count(e) from Etudiant e "
            + "where e.encadrant is not null group by e.encadrant.id")
    List<Object[]> countEtudiantsParEnseignantId();

    /**
     * Charge de supervision : nombre d'etudiants encadres par enseignant.
     * Chaque ligne = {nom, prenom, total}. Agregation faite en base (pas de
     * chargement complet de la table puis comptage en memoire).
     */
    @Query("select e.encadrant.nom, e.encadrant.prenom, count(e) from Etudiant e "
            + "where e.encadrant is not null "
            + "group by e.encadrant.id, e.encadrant.nom, e.encadrant.prenom "
            + "order by count(e) desc")
    List<Object[]> countEtudiantsParEnseignant();
}

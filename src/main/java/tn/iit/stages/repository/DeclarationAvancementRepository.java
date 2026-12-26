package tn.iit.stages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.iit.stages.model.DeclarationAvancement;

import java.util.List;

public interface DeclarationAvancementRepository extends JpaRepository<DeclarationAvancement, Long> {

    List<DeclarationAvancement> findByStageIdOrderByDateDeclarationDesc(Long stageId);

    long countByStageEtudiantEncadrantId(Long enseignantId);

    /**
     * Progression moyenne declaree par date (toutes les declarations reelles).
     * Chaque ligne = {date, pourcentage moyen}. Sert au graphique d'evolution
     * dans le temps. Aucune donnee historique n'est fabriquee : si la table est
     * vide, la serie est vide.
     */
    @Query("select d.dateDeclaration, avg(d.pourcentage) from DeclarationAvancement d "
            + "where d.dateDeclaration is not null "
            + "group by d.dateDeclaration order by d.dateDeclaration asc")
    List<Object[]> progressionMoyenneParDate();

    /**
     * Meme serie, limitee aux etudiants encadres par un enseignant donne.
     */
    @Query("select d.dateDeclaration, avg(d.pourcentage) from DeclarationAvancement d "
            + "where d.dateDeclaration is not null and d.stage.etudiant.encadrant.id = :enseignantId "
            + "group by d.dateDeclaration order by d.dateDeclaration asc")
    List<Object[]> progressionMoyenneParDatePourEncadrant(
            @Param("enseignantId") Long enseignantId);
}

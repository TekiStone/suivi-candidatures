package fr.conesa.candidatures.evenement;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EvenementRepository extends JpaRepository<Evenement, Long> {

    /** Chronologie d'une candidature, contact chargé dans la même requête (évite le N+1). */
    @Query("select e from Evenement e left join fetch e.contact "
         + "where e.candidature.id = :candidatureId order by e.date desc, e.id desc")
    List<Evenement> chronologie(@Param("candidatureId") Long candidatureId);
}

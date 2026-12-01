package fr.conesa.candidatures.contact;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactRepository extends JpaRepository<Contact, Long> {
    /** Contacts actifs en premier, puis par nom. */
    List<Contact> findByCandidature_IdOrderByActifDescNomAsc(Long candidatureId);
}

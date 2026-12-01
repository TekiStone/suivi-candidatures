package fr.conesa.candidatures.evenement;

import fr.conesa.candidatures.candidature.Candidature;
import fr.conesa.candidatures.candidature.CandidatureRepository;
import fr.conesa.candidatures.contact.Contact;
import fr.conesa.candidatures.contact.ContactRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class EvenementService {

    private final EvenementRepository repo;
    private final CandidatureRepository candidatures;
    private final ContactRepository contacts;
    private final Clock horloge;

    public EvenementService(EvenementRepository repo, CandidatureRepository candidatures,
                            ContactRepository contacts, Clock horloge) {
        this.repo = repo;
        this.candidatures = candidatures;
        this.contacts = contacts;
        this.horloge = horloge;
    }

    @Transactional(readOnly = true)
    public List<Evenement> chronologie(Long candidatureId) {
        if (!candidatures.existsById(candidatureId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidature " + candidatureId + " introuvable");
        }
        return repo.chronologie(candidatureId);
    }

    public Evenement ajouter(Long candidatureId, EvenementSaisie saisie) {
        Candidature c = candidatures.findById(candidatureId).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidature " + candidatureId + " introuvable"));
        Evenement e = new Evenement();
        e.setCandidature(c);
        appliquer(e, saisie, candidatureId);
        return repo.save(e);
    }

    public Evenement modifier(Long id, EvenementSaisie saisie) {
        Evenement e = trouver(id);
        appliquer(e, saisie, e.getCandidatureId());
        return repo.save(e);
    }

    public void supprimer(Long id) {
        repo.delete(trouver(id));
    }

    /** Événement automatique daté d'aujourd'hui (appelé par les autres services). */
    public void journaliser(Long candidatureId, TypeEvenement type, String description) {
        journaliser(candidatureId, LocalDate.now(horloge), type, description);
    }

    /** Événement automatique à une date donnée. */
    public void journaliser(Long candidatureId, LocalDate date, TypeEvenement type, String description) {
        if (candidatureId == null) {
            return;
        }
        Evenement e = new Evenement();
        e.setCandidature(candidatures.getReferenceById(candidatureId));
        e.setDate(date);
        e.setType(type);
        e.setDescription(description);
        e.setAutomatique(true);
        repo.save(e);
    }

    private void appliquer(Evenement e, EvenementSaisie saisie, Long candidatureId) {
        e.setDate(saisie.date());
        e.setType(saisie.type());
        e.setDescription(saisie.description());
        if (saisie.contactId() == null) {
            e.setContact(null);
            return;
        }
        Contact contact = contacts.findById(saisie.contactId()).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contact " + saisie.contactId() + " introuvable"));
        if (!Objects.equals(contact.getCandidatureId(), candidatureId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ce contact n'appartient pas à cette candidature");
        }
        e.setContact(contact);
    }

    private Evenement trouver(Long id) {
        return repo.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Événement " + id + " introuvable"));
    }
}

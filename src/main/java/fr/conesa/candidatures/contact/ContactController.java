package fr.conesa.candidatures.contact;

import fr.conesa.candidatures.candidature.CandidatureService;
import fr.conesa.candidatures.evenement.EvenementService;
import fr.conesa.candidatures.evenement.TypeEvenement;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ContactController {

    private final ContactRepository repo;
    private final CandidatureService candidatures;
    private final EvenementService evenements;

    public ContactController(ContactRepository repo, CandidatureService candidatures, EvenementService evenements) {
        this.repo = repo;
        this.candidatures = candidatures;
        this.evenements = evenements;
    }

    @GetMapping("/candidatures/{id}/contacts")
    public List<Contact> lister(@PathVariable Long id) {
        candidatures.trouver(id);
        return repo.findByCandidature_IdOrderByActifDescNomAsc(id);
    }

    @PostMapping("/candidatures/{id}/contacts")
    @ResponseStatus(HttpStatus.CREATED)
    public Contact ajouter(@PathVariable Long id, @Valid @RequestBody Contact c) {
        c.setCandidature(candidatures.trouver(id));
        Contact cree = repo.save(c);
        evenements.journaliser(id, TypeEvenement.CHANGEMENT_CONTACT, "Nouveau contact : " + cree.getNom());
        return cree;
    }

    @PutMapping("/contacts/{id}")
    public Contact modifier(@PathVariable Long id, @Valid @RequestBody Contact c) {
        Contact existant = trouver(id);
        boolean etaitActif = existant.isActif();
        existant.majDepuis(c);
        Contact enregistre = repo.save(existant);
        if (etaitActif != enregistre.isActif()) {
            String description = enregistre.isActif()
                ? enregistre.getNom() + " est de nouveau un contact actif"
                : enregistre.getNom() + " n'est plus un contact actif";
            evenements.journaliser(enregistre.getCandidatureId(), TypeEvenement.CHANGEMENT_CONTACT, description);
        }
        return enregistre;
    }

    @DeleteMapping("/contacts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) { repo.delete(trouver(id)); }

    private Contact trouver(Long id) {
        return repo.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contact " + id + " introuvable"));
    }
}

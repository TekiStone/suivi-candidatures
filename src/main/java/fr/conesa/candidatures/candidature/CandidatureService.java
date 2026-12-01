package fr.conesa.candidatures.candidature;

import fr.conesa.candidatures.evenement.EvenementService;
import fr.conesa.candidatures.evenement.TypeEvenement;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class CandidatureService {

    public static final int ALERTE_ECHEANCE_JOURS = 3;
    static final Set<Statut> EN_ATTENTE = EnumSet.of(Statut.ENVOYEE, Statut.RELANCEE);
    static final Set<Statut> CLOTUREES = EnumSet.of(Statut.OFFRE, Statut.REFUSEE, Statut.ABANDONNEE);
    private static final DateTimeFormatter FORMAT_FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final CandidatureRepository repo;
    private final EvenementService evenements;
    private final Clock horloge;

    public CandidatureService(CandidatureRepository repo, EvenementService evenements, Clock horloge) {
        this.repo = repo;
        this.evenements = evenements;
        this.horloge = horloge;
    }

    @Transactional(readOnly = true)
    public List<Candidature> lister(Statut statut) {
        return statut == null ? repo.findAll() : repo.findByStatutOrderByDateLimiteAsc(statut);
    }

    @Transactional(readOnly = true)
    public Candidature trouver(Long id) {
        return repo.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidature " + id + " introuvable"));
    }

    public Candidature creer(Candidature c) {
        appliquerRegleRelance(c);
        Candidature creee = repo.save(c);
        if (creee.getDateCandidature() != null && creee.getStatut() != Statut.A_ENVOYER) {
            evenements.journaliser(creee.getId(), creee.getDateCandidature(), TypeEvenement.ENVOI, "Candidature envoyée");
        }
        return creee;
    }

    /**
     * Si la date d'envoi change et que la relance n'a pas été modifiée à la main
     * dans la même saisie, la relance est recalculée à partir de la nouvelle date.
     * Les changements de statut et le premier envoi sont journalisés.
     */
    public Candidature modifier(Long id, Candidature c) {
        Candidature existante = trouver(id);
        LocalDate ancienneDateEnvoi = existante.getDateCandidature();
        LocalDate ancienneRelance = existante.getDateRelance();
        Statut ancienStatut = existante.getStatut();

        existante.majDepuis(c);

        boolean dateEnvoiModifiee = !Objects.equals(ancienneDateEnvoi, existante.getDateCandidature());
        boolean relanceSaisieALaMain = !Objects.equals(ancienneRelance, existante.getDateRelance());
        if (dateEnvoiModifiee && !relanceSaisieALaMain) {
            existante.setDateRelance(null);
        }
        appliquerRegleRelance(existante);
        Candidature enregistree = repo.save(existante);

        if (ancienneDateEnvoi == null && enregistree.getDateCandidature() != null
                && enregistree.getStatut() != Statut.A_ENVOYER) {
            evenements.journaliser(enregistree.getId(), enregistree.getDateCandidature(),
                TypeEvenement.ENVOI, "Candidature envoyée");
        }
        if (ancienStatut != enregistree.getStatut()) {
            evenements.journaliser(enregistree.getId(), TypeEvenement.CHANGEMENT_STATUT,
                "Statut : " + ancienStatut.getLibelle() + " → " + enregistree.getStatut().getLibelle());
        }
        return enregistree;
    }

    public void supprimer(Long id) {
        repo.delete(trouver(id));
    }

    /** Enregistre une relance faite aujourd'hui et planifie la suivante selon le secteur. */
    public Candidature relancer(Long id) {
        Candidature c = trouver(id);
        c.setStatut(Statut.RELANCEE);
        c.setDateRelance(aujourdhui().plusDays(delaiRelance(c)));
        Candidature enregistree = repo.save(c);
        evenements.journaliser(enregistree.getId(), TypeEvenement.RELANCE,
            "Relance effectuée. Prochaine relance le " + enregistree.getDateRelance().format(FORMAT_FR));
        return enregistree;
    }

    @Transactional(readOnly = true)
    public List<Candidature> aRelancer() {
        return repo.findByStatutInAndDateRelanceLessThanEqualOrderByDateRelanceAsc(EN_ATTENTE, aujourdhui());
    }

    @Transactional(readOnly = true)
    public List<Candidature> echeancesProches() {
        return repo.findByStatutAndDateLimiteLessThanEqualOrderByDateLimiteAsc(
            Statut.A_ENVOYER, aujourdhui().plusDays(ALERTE_ECHEANCE_JOURS));
    }

    /** Règle métier : relance après l'envoi (7 j privé, 30 j public), aucune relance une fois close. */
    void appliquerRegleRelance(Candidature c) {
        if (CLOTUREES.contains(c.getStatut())) {
            c.setDateRelance(null);
            return;
        }
        if (c.getDateRelance() == null && EN_ATTENTE.contains(c.getStatut()) && c.getDateCandidature() != null) {
            c.setDateRelance(c.getDateCandidature().plusDays(delaiRelance(c)));
        }
    }

    static int delaiRelance(Candidature c) {
        Secteur secteur = c.getSecteur() != null ? c.getSecteur() : Secteur.PRIVE;
        return secteur.getDelaiRelanceJours();
    }

    private LocalDate aujourdhui() {
        return LocalDate.now(horloge);
    }
}

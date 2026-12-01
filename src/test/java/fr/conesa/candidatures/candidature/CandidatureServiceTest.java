package fr.conesa.candidatures.candidature;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.conesa.candidatures.evenement.EvenementService;
import fr.conesa.candidatures.evenement.TypeEvenement;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CandidatureServiceTest {

    private final Clock horloge = Clock.fixed(Instant.parse("2026-11-30T09:00:00Z"), ZoneId.of("Europe/Paris"));
    private final CandidatureRepository repo = mock(CandidatureRepository.class);
    private final EvenementService evenements = mock(EvenementService.class);
    private final CandidatureService service = new CandidatureService(repo, evenements, horloge);

    private Candidature candidature(Statut statut, LocalDate envoi) {
        Candidature c = new Candidature();
        c.setEntreprise("Entreprise");
        c.setPoste("Poste");
        c.setStatut(statut);
        c.setDateCandidature(envoi);
        return c;
    }

    /** Simule un PUT : la base contient "existante", le client envoie "saisie". */
    private Candidature modifier(Candidature existante, Candidature saisie) {
        when(repo.findById(1L)).thenReturn(Optional.of(existante));
        when(repo.save(any())).thenAnswer(appel -> appel.getArgument(0));
        return service.modifier(1L, saisie);
    }

    @Test
    void relancePrevueAJPlus7PourLePrive() {
        Candidature c = candidature(Statut.ENVOYEE, LocalDate.of(2026, 11, 19));
        service.appliquerRegleRelance(c);
        assertThat(c.getDateRelance()).isEqualTo(LocalDate.of(2026, 11, 26));
    }

    @Test
    void relancePrevueAJPlus30PourLePublic() {
        Candidature c = candidature(Statut.ENVOYEE, LocalDate.of(2026, 11, 25));
        c.setSecteur(Secteur.PUBLIC);
        service.appliquerRegleRelance(c);
        assertThat(c.getDateRelance()).isEqualTo(LocalDate.of(2026, 12, 25));
    }

    @Test
    void pasDeRelanceTantQueRienNEstEnvoye() {
        Candidature c = candidature(Statut.A_ENVOYER, null);
        service.appliquerRegleRelance(c);
        assertThat(c.getDateRelance()).isNull();
    }

    @Test
    void plusDeRelanceUneFoisCloturee() {
        Candidature c = candidature(Statut.REFUSEE, LocalDate.of(2026, 11, 19));
        c.setDateRelance(LocalDate.of(2026, 11, 26));
        service.appliquerRegleRelance(c);
        assertThat(c.getDateRelance()).isNull();
    }

    @Test
    void changerLaDateDEnvoiRecalculeLaRelance() {
        Candidature existante = candidature(Statut.ENVOYEE, LocalDate.of(2026, 11, 19));
        existante.setDateRelance(LocalDate.of(2026, 11, 26));
        Candidature saisie = candidature(Statut.ENVOYEE, LocalDate.of(2026, 11, 30));
        saisie.setDateRelance(LocalDate.of(2026, 11, 26));

        assertThat(modifier(existante, saisie).getDateRelance()).isEqualTo(LocalDate.of(2026, 12, 7));
    }

    @Test
    void relanceSaisieALaMainPrioritaireSurLeRecalcul() {
        Candidature existante = candidature(Statut.ENVOYEE, LocalDate.of(2026, 11, 19));
        existante.setDateRelance(LocalDate.of(2026, 11, 26));
        Candidature saisie = candidature(Statut.ENVOYEE, LocalDate.of(2026, 11, 30));
        saisie.setDateRelance(LocalDate.of(2026, 12, 15));

        assertThat(modifier(existante, saisie).getDateRelance()).isEqualTo(LocalDate.of(2026, 12, 15));
    }

    @Test
    void changerLeSecteurNeTouchePasUneRelanceExistante() {
        Candidature existante = candidature(Statut.ENVOYEE, LocalDate.of(2026, 11, 25));
        existante.setDateRelance(LocalDate.of(2027, 1, 15));
        Candidature saisie = candidature(Statut.ENVOYEE, LocalDate.of(2026, 11, 25));
        saisie.setSecteur(Secteur.PUBLIC);
        saisie.setDateRelance(LocalDate.of(2027, 1, 15));

        assertThat(modifier(existante, saisie).getDateRelance()).isEqualTo(LocalDate.of(2027, 1, 15));
    }

    @Test
    void relanceFaiteReplanifieEtJournalise() {
        Candidature existante = candidature(Statut.ENVOYEE, LocalDate.of(2026, 11, 25));
        existante.setSecteur(Secteur.PUBLIC);
        when(repo.findById(1L)).thenReturn(Optional.of(existante));
        when(repo.save(any())).thenAnswer(appel -> appel.getArgument(0));

        Candidature relancee = service.relancer(1L);

        assertThat(relancee.getStatut()).isEqualTo(Statut.RELANCEE);
        assertThat(relancee.getDateRelance()).isEqualTo(LocalDate.of(2026, 12, 30));
        verify(evenements).journaliser(any(), eq(TypeEvenement.RELANCE), anyString());
    }

    @Test
    void changementDeStatutJournalise() {
        Candidature existante = candidature(Statut.ENVOYEE, LocalDate.of(2026, 11, 19));
        Candidature saisie = candidature(Statut.ENTRETIEN, LocalDate.of(2026, 11, 19));

        modifier(existante, saisie);

        verify(evenements).journaliser(any(), eq(TypeEvenement.CHANGEMENT_STATUT), eq("Statut : Envoyée → Entretien"));
    }

    @Test
    void pasDEvenementDeStatutSiLeStatutNeChangePas() {
        Candidature existante = candidature(Statut.ENVOYEE, LocalDate.of(2026, 11, 19));
        Candidature saisie = candidature(Statut.ENVOYEE, LocalDate.of(2026, 11, 19));
        saisie.setNotes("Simple modification des notes");

        modifier(existante, saisie);

        verify(evenements, never()).journaliser(any(), eq(TypeEvenement.CHANGEMENT_STATUT), anyString());
    }
}

package fr.conesa.candidatures.evenement;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/** Ce que l'interface envoie pour créer ou modifier un événement (DTO). */
public record EvenementSaisie(@NotNull LocalDate date, @NotNull TypeEvenement type, String description, Long contactId) {
}

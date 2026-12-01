package fr.conesa.candidatures.evenement;

import com.fasterxml.jackson.annotation.JsonIgnore;
import fr.conesa.candidatures.candidature.Candidature;
import fr.conesa.candidatures.contact.Contact;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "evenement")
public class Evenement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidature_id", nullable = false)
    private Candidature candidature;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contact_id")
    private Contact contact;

    @Column(name = "date_evenement", nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TypeEvenement type;

    @Column(columnDefinition = "text") private String description;
    @Column(nullable = false) private boolean automatique;
    @Column(nullable = false, updatable = false) private OffsetDateTime creeLe;

    @PrePersist
    void avantCreation() { creeLe = OffsetDateTime.now(); }

    public Long getId() { return id; }
    public Long getCandidatureId() { return candidature != null ? candidature.getId() : null; }
    public void setCandidature(Candidature v) { candidature = v; }
    public Long getContactId() { return contact != null ? contact.getId() : null; }
    public String getContactNom() { return contact != null ? contact.getNom() : null; }
    public void setContact(Contact v) { contact = v; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate v) { date = v; }
    public TypeEvenement getType() { return type; }
    public void setType(TypeEvenement v) { type = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { description = v; }
    public boolean isAutomatique() { return automatique; }
    public void setAutomatique(boolean v) { automatique = v; }
    public OffsetDateTime getCreeLe() { return creeLe; }
}

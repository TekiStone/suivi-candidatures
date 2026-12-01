package fr.conesa.candidatures.candidature;

public enum Statut {
    A_ENVOYER("À envoyer"), ENVOYEE("Envoyée"), RELANCEE("Relancée"), ENTRETIEN("Entretien"),
    OFFRE("Offre"), REFUSEE("Refusée"), ABANDONNEE("Abandonnée");

    private final String libelle;

    Statut(String libelle) { this.libelle = libelle; }

    public String getLibelle() { return libelle; }
}

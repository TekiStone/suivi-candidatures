package fr.conesa.candidatures.candidature;

/** Secteur de l'employeur : détermine le délai avant relance. */
public enum Secteur {
    PRIVE(7),
    PUBLIC(30);

    private final int delaiRelanceJours;

    Secteur(int delaiRelanceJours) { this.delaiRelanceJours = delaiRelanceJours; }

    public int getDelaiRelanceJours() { return delaiRelanceJours; }
}

package shop.collector.articles.categories;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "categorie")
public class Categorie {

    @Id
    private UUID id;

    @Column(nullable = false, length = 80)
    private String nom;

    @Column(name = "nom_normalise", nullable = false, unique = true, length = 80)
    private String nomNormalise;

    @Column(name = "cree_le", nullable = false)
    private Instant creeLe;

    protected Categorie() {
    }

    public Categorie(String nom) {
        this.id = UUID.randomUUID();
        this.nom = nom.strip();
        this.nomNormalise = normaliser(nom);
        this.creeLe = Instant.now();
    }

    public static String normaliser(String nom) {
        return nom.strip().toLowerCase(Locale.ROOT);
    }

    public UUID getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public Instant getCreeLe() {
        return creeLe;
    }
}

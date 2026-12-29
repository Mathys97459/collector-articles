package shop.collector.articles.annonces;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "article")
public class Article {

    @Id
    private UUID id;

    @Column(name = "vendeur_id", nullable = false)
    private String vendeurId;

    @Column(name = "categorie_id", nullable = false)
    private UUID categorieId;

    @Column(nullable = false)
    private String titre;

    @Column(nullable = false, length = 4000)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prix;

    @Column(name = "frais_port", nullable = false, precision = 10, scale = 2)
    private BigDecimal fraisPort;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "article_photo", joinColumns = @JoinColumn(name = "article_id"))
    @OrderColumn(name = "position")
    @Column(name = "url")
    private List<String> photos = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut statut;

    @Column(name = "motif_rejet")
    private String motifRejet;

    @Column(name = "soumis_le", nullable = false)
    private Instant soumisLe;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    protected Article() {
    }

    public Article(String vendeurId, UUID categorieId, String titre, String description,
                   BigDecimal prix, BigDecimal fraisPort, List<String> photos) {
        this.id = UUID.randomUUID();
        this.vendeurId = vendeurId;
        this.categorieId = categorieId;
        this.titre = titre.strip();
        this.description = description.strip();
        this.prix = prix;
        this.fraisPort = fraisPort;
        this.photos = new ArrayList<>(photos);
        this.statut = Statut.EN_ATTENTE_CONTROLE;
        this.soumisLe = Instant.now();
        this.modifieLe = this.soumisLe;
    }

    /** Résultat positif du contrôle automatique. */
    public void publier() {
        this.statut = Statut.PUBLIE;
        this.motifRejet = null;
        this.modifieLe = Instant.now();
    }

    /** Résultat négatif du contrôle automatique : le motif est affiché au vendeur. */
    public void rejeter(String motif) {
        this.statut = Statut.REJETE;
        this.motifRejet = motif.length() > 500 ? motif.substring(0, 500) : motif;
        this.modifieLe = Instant.now();
    }

    /** US9 : change le prix et rend l'ancien, pour l'événement article.prix-modifie. */
    public BigDecimal changerPrix(BigDecimal nouveauPrix) {
        if (nouveauPrix == null || nouveauPrix.signum() <= 0) {
            throw new IllegalArgumentException("Le prix doit être strictement positif");
        }
        BigDecimal ancien = this.prix;
        this.prix = nouveauPrix;
        this.modifieLe = Instant.now();
        return ancien;
    }

    public boolean appartientA(String compteId) {
        return vendeurId.equals(compteId);
    }

    public UUID getId() {
        return id;
    }

    public String getVendeurId() {
        return vendeurId;
    }

    public UUID getCategorieId() {
        return categorieId;
    }

    public String getTitre() {
        return titre;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrix() {
        return prix;
    }

    public BigDecimal getFraisPort() {
        return fraisPort;
    }

    public List<String> getPhotos() {
        return List.copyOf(photos);
    }

    public Statut getStatut() {
        return statut;
    }

    public String getMotifRejet() {
        return motifRejet;
    }

    public Instant getSoumisLe() {
        return soumisLe;
    }

    public Instant getModifieLe() {
        return modifieLe;
    }
}

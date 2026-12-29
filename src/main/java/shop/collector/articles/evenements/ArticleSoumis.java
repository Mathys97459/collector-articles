package shop.collector.articles.evenements;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Événement du topic article.soumis : tout ce dont le contrôle automatique a besoin. */
public record ArticleSoumis(
    UUID articleId,
    String vendeurId,
    UUID categorieId,
    String categorie,
    String titre,
    String description,
    BigDecimal prix,
    BigDecimal fraisPort,
    List<String> photos,
    Instant soumisLe) {
}

package shop.collector.articles.evenements;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Événement du topic article.prix-modifie. Contrat public : lu par catalogue, notifications
 * et antifraude (interne ou outil acheté). Tout changement de ce format doit rester compatible.
 */
public record PrixModifie(
    UUID articleId,
    String vendeurId,
    UUID categorieId,
    String titre,
    BigDecimal ancienPrix,
    BigDecimal nouveauPrix,
    Instant modifieLe) {
}

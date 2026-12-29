package shop.collector.articles.evenements;

import java.util.List;
import java.util.UUID;

/**
 * Champs lus dans article.publie et article.rejete (publiés par moderation).
 * Les autres champs de l'événement sont ignorés : le service tolère l'ajout de champs.
 */
public record ResultatControle(UUID articleId, List<String> motifs) {
}

package shop.collector.articles.annonces;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import shop.collector.articles.evenements.PublieurEvenements;
import shop.collector.articles.evenements.ResultatControle;
import shop.collector.articles.evenements.Topics;

/** US5 : met à jour le statut de l'article selon la décision du service moderation. */
@Component
public class SuiviControle {

    private static final Logger LOG = LoggerFactory.getLogger(SuiviControle.class);

    private final ArticleRepository articles;
    private final PublieurEvenements evenements;

    public SuiviControle(ArticleRepository articles, PublieurEvenements evenements) {
        this.articles = articles;
        this.evenements = evenements;
    }

    @KafkaListener(topics = Topics.ARTICLE_PUBLIE)
    @Transactional
    public void publie(String message) {
        ResultatControle resultat = evenements.lire(message, ResultatControle.class);
        articles.findById(resultat.articleId()).ifPresentOrElse(Article::publier,
            () -> LOG.warn("Article publié inconnu : {}", resultat.articleId()));
    }

    @KafkaListener(topics = Topics.ARTICLE_REJETE)
    @Transactional
    public void rejete(String message) {
        ResultatControle resultat = evenements.lire(message, ResultatControle.class);
        String motif = resultat.motifs() == null ? "Refusé par le contrôle automatique" : String.join(" ; ", resultat.motifs());
        articles.findById(resultat.articleId()).ifPresentOrElse(a -> a.rejeter(motif),
            () -> LOG.warn("Article rejeté inconnu : {}", resultat.articleId()));
    }
}

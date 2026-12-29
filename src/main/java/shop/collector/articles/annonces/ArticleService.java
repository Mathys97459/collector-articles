package shop.collector.articles.annonces;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import shop.collector.articles.categories.Categorie;
import shop.collector.articles.categories.CategorieRepository;
import shop.collector.articles.evenements.ArticleSoumis;
import shop.collector.articles.evenements.PrixModifie;
import shop.collector.articles.evenements.PublieurEvenements;
import shop.collector.articles.evenements.Topics;

@Service
public class ArticleService {

    private final ArticleRepository articles;
    private final CategorieRepository categories;
    private final PublieurEvenements evenements;

    public ArticleService(ArticleRepository articles, CategorieRepository categories, PublieurEvenements evenements) {
        this.articles = articles;
        this.categories = categories;
        this.evenements = evenements;
    }

    /**
     * US4 : enregistre l'article « en attente de contrôle » et publie article.soumis.
     * La publication a lieu dans la transaction : si Kafka refuse l'événement, l'article n'est pas enregistré.
     * Limite connue : un échec du commit après l'envoi laisserait un événement orphelin (voir remédiation, outbox).
     */
    @Transactional
    public Article soumettre(String vendeurId, UUID categorieId, String titre, String description,
                             BigDecimal prix, BigDecimal fraisPort, List<String> photos) {
        Categorie categorie = categories.findById(categorieId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Catégorie inconnue"));
        Article article = articles.save(new Article(vendeurId, categorieId, titre, description, prix, fraisPort, photos));
        evenements.publier(Topics.ARTICLE_SOUMIS, article.getId().toString(), new ArticleSoumis(
            article.getId(), vendeurId, categorieId, categorie.getNom(), article.getTitre(), article.getDescription(),
            article.getPrix(), article.getFraisPort(), article.getPhotos(), article.getSoumisLe()));
        return article;
    }

    /**
     * US9 : seul le vendeur propriétaire change le prix. Chaque changement effectif publie article.prix-modifie,
     * lu par les notifications et l'antifraude ; un prix identique ne publie rien.
     */
    @Transactional
    public Article changerPrix(String vendeurId, UUID articleId, BigDecimal nouveauPrix) {
        Article article = articles.findById(articleId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article introuvable"));
        if (!article.appartientA(vendeurId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cet article appartient à un autre vendeur");
        }
        if (article.getPrix().compareTo(nouveauPrix) == 0) {
            return article;
        }
        BigDecimal ancien = article.changerPrix(nouveauPrix);
        evenements.publier(Topics.PRIX_MODIFIE, articleId.toString(), new PrixModifie(articleId, vendeurId,
            article.getCategorieId(), article.getTitre(), ancien, nouveauPrix, article.getModifieLe()));
        return article;
    }

    @Transactional(readOnly = true)
    public List<Article> mesArticles(String vendeurId) {
        return articles.findByVendeurIdOrderBySoumisLeDesc(vendeurId);
    }
}

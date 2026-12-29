package shop.collector.articles.annonces;

import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static shop.collector.articles.Jetons.vendeur;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.test.web.servlet.MockMvc;

import shop.collector.articles.EnvoiKafka;
import shop.collector.articles.TestDeService;
import shop.collector.articles.categories.Categorie;
import shop.collector.articles.categories.CategorieRepository;
import shop.collector.articles.evenements.Topics;

/** US5 côté articles (Mathys97459/collector-app#12) : statut et motif visibles par le vendeur. */
@TestDeService
class SuiviControleTest {

    @Autowired
    EmbeddedKafkaBroker broker;

    @Autowired
    ArticleRepository articles;

    @Autowired
    CategorieRepository categories;

    @Autowired
    MockMvc mvc;

    private Article enAttente(String vendeur) {
        UUID categorie = categories.save(new Categorie("Cat " + UUID.randomUUID())).getId();
        return articles.save(new Article(vendeur, categorie, "Vinyle", "Pressage original en très bon état",
            new BigDecimal("10"), BigDecimal.ZERO, List.of("https://img.collector.test/1.jpg")));
    }

    @Test
    void unArticlePublieParLaModerationPasseAuStatutPublie() throws Exception {
        Article article = enAttente("v-10");
        // Champ supplémentaire « titre » : le service doit l'ignorer.
        EnvoiKafka.envoyer(broker, Topics.ARTICLE_PUBLIE, article.getId().toString(),
            "{\"articleId\":\"" + article.getId() + "\",\"titre\":\"Vinyle\"}");

        await().atMost(Duration.ofSeconds(15))
            .until(() -> articles.findById(article.getId()).orElseThrow().getStatut() == Statut.PUBLIE);
    }

    @Test
    void leMotifDeRejetEstVisibleParLeVendeur() throws Exception {
        Article article = enAttente("v-11");
        EnvoiKafka.envoyer(broker, Topics.ARTICLE_REJETE, article.getId().toString(),
            "{\"articleId\":\"" + article.getId() + "\",\"motifs\":[\"Au moins une photo est obligatoire\"]}");

        await().atMost(Duration.ofSeconds(15))
            .until(() -> articles.findById(article.getId()).orElseThrow().getStatut() == Statut.REJETE);
        mvc.perform(get("/api/articles/mes-articles").with(vendeur("v-11")))
            .andExpect(jsonPath("$[0].statut").value("REJETE"))
            .andExpect(jsonPath("$[0].motifRejet").value("Au moins une photo est obligatoire"));
    }
}

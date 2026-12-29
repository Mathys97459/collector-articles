package shop.collector.articles.annonces;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static shop.collector.articles.Jetons.acheteur;
import static shop.collector.articles.Jetons.vendeur;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

import shop.collector.articles.EcouteKafka;
import shop.collector.articles.TestDeService;
import shop.collector.articles.categories.Categorie;
import shop.collector.articles.categories.CategorieRepository;
import shop.collector.articles.evenements.Topics;

/** Critères d'acceptation de l'US9 (Mathys97459/collector-app#16). */
@TestDeService
class ModificationPrixApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    EmbeddedKafkaBroker broker;

    @Autowired
    ArticleRepository articles;

    @Autowired
    CategorieRepository categories;

    Article article;

    @BeforeEach
    void preparer() {
        UUID categorie = categories.save(new Categorie("Cat " + UUID.randomUUID())).getId();
        article = articles.save(new Article("v-20", categorie, "Montre Lip 1970", "Montre mécanique, révisée en 2025",
            new BigDecimal("300.00"), new BigDecimal("8.00"), List.of("https://img.collector.test/1.jpg")));
    }

    private MockHttpServletRequestBuilder nouveauPrix(UUID id, String prix) {
        return patch("/api/articles/" + id + "/prix").contentType(MediaType.APPLICATION_JSON).content("{\"prix\":" + prix + "}");
    }

    @Test
    void leVendeurChangeLePrixEtLEvenementEstPublie() throws Exception {
        mvc.perform(nouveauPrix(article.getId(), "250.00").with(vendeur("v-20")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.prix").value(250.0));

        String evenement = EcouteKafka.attendre(broker, Topics.PRIX_MODIFIE, article.getId().toString()).orElseThrow();
        assertThat(JsonPath.<Double>read(evenement, "$.ancienPrix")).isEqualTo(300.0);
        assertThat(JsonPath.<Double>read(evenement, "$.nouveauPrix")).isEqualTo(250.0);
        assertThat(JsonPath.<String>read(evenement, "$.vendeurId")).isEqualTo("v-20");
    }

    @Test
    void unJetonVendeurEstRequis() throws Exception {
        mvc.perform(nouveauPrix(article.getId(), "250")).andExpect(status().isUnauthorized());
        mvc.perform(nouveauPrix(article.getId(), "250").with(acheteur("v-20"))).andExpect(status().isForbidden());
    }

    @Test
    void unAutreVendeurEstRefuse() throws Exception {
        mvc.perform(nouveauPrix(article.getId(), "1").with(vendeur("v-21"))).andExpect(status().isForbidden());
        assertThat(articles.findById(article.getId()).orElseThrow().getPrix()).isEqualByComparingTo("300.00");
    }

    @Test
    void lePrixDoitEtreStrictementPositif() throws Exception {
        mvc.perform(nouveauPrix(article.getId(), "0").with(vendeur("v-20"))).andExpect(status().isBadRequest());
        mvc.perform(nouveauPrix(article.getId(), "-10").with(vendeur("v-20"))).andExpect(status().isBadRequest());
    }

    @Test
    void unArticleInconnuDonne404() throws Exception {
        mvc.perform(nouveauPrix(UUID.randomUUID(), "10").with(vendeur("v-20"))).andExpect(status().isNotFound());
    }

    @Test
    void unPrixIdentiqueNePublieRien() throws Exception {
        mvc.perform(nouveauPrix(article.getId(), "300.00").with(vendeur("v-20"))).andExpect(status().isOk());
        assertThat(EcouteKafka.attendre(broker, Topics.PRIX_MODIFIE, article.getId().toString(), 3)).isEmpty();
    }
}

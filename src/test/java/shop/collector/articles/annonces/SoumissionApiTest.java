package shop.collector.articles.annonces;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static shop.collector.articles.Jetons.acheteur;
import static shop.collector.articles.Jetons.vendeur;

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

/** Critères d'acceptation de l'US4 (Mathys97459/collector-app#11). */
@TestDeService
class SoumissionApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    EmbeddedKafkaBroker broker;

    @Autowired
    CategorieRepository categories;

    @Autowired
    ArticleRepository articles;

    UUID categorieId;

    @BeforeEach
    void preparer() {
        articles.deleteAll();
        categories.deleteAll();
        categorieId = categories.save(new Categorie("Vinyles")).getId();
    }

    private MockHttpServletRequestBuilder soumission(String json) {
        return post("/api/articles").contentType(MediaType.APPLICATION_JSON).content(json);
    }

    private String article(String prix, String photos) {
        return """
            {"categorieId":"%s","titre":"Vinyle Pink Floyd 1973","description":"Pressage original, pochette en très bon état, disque sans rayure.",
             "prix":%s,"fraisPort":6.50,"photos":%s}""".formatted(categorieId, prix, photos);
    }

    @Test
    void lArticleSoumisEstEnAttenteDeControleEtLEvenementEstPublie() throws Exception {
        String reponse = mvc.perform(soumission(article("120.00", "[\"https://img.collector.test/1.jpg\"]")).with(vendeur("v-1")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.statut").value("EN_ATTENTE_CONTROLE"))
            .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(reponse, "$.id");

        String evenement = EcouteKafka.attendre(broker, Topics.ARTICLE_SOUMIS, id).orElseThrow();
        assertThat(JsonPath.<String>read(evenement, "$.vendeurId")).isEqualTo("v-1");
        assertThat(JsonPath.<String>read(evenement, "$.categorie")).isEqualTo("Vinyles");
        assertThat(JsonPath.<Double>read(evenement, "$.prix")).isEqualTo(120.0);
    }

    @Test
    void lesChampsObligatoiresSontVerifies() throws Exception {
        mvc.perform(soumission(article("0", "[\"https://img.collector.test/1.jpg\"]")).with(vendeur("v-1")))
            .andExpect(status().isBadRequest());
        mvc.perform(soumission(article("10", "[]")).with(vendeur("v-1")))
            .andExpect(status().isBadRequest());
        mvc.perform(soumission(article("10", "[\"http://non-chiffre.test/1.jpg\"]")).with(vendeur("v-1")))
            .andExpect(status().isBadRequest());
        mvc.perform(soumission("{\"titre\":\"Sans le reste\"}").with(vendeur("v-1")))
            .andExpect(status().isBadRequest());
        assertThat(articles.count()).isZero();
    }

    @Test
    void uneCategorieInconnueEstRefusee() throws Exception {
        categorieId = UUID.randomUUID();
        mvc.perform(soumission(article("10", "[\"https://img.collector.test/1.jpg\"]")).with(vendeur("v-1")))
            .andExpect(status().isBadRequest());
    }

    @Test
    void unAcheteurSansRoleVendeurNePeutPasSoumettre() throws Exception {
        mvc.perform(soumission(article("10", "[\"https://img.collector.test/1.jpg\"]")).with(acheteur("a-1")))
            .andExpect(status().isForbidden());
    }

    @Test
    void leVendeurNeVoitQueSesArticles() throws Exception {
        mvc.perform(soumission(article("10", "[\"https://img.collector.test/1.jpg\"]")).with(vendeur("v-1")));
        mvc.perform(soumission(article("20", "[\"https://img.collector.test/2.jpg\"]")).with(vendeur("v-2")));

        mvc.perform(get("/api/articles/mes-articles").with(vendeur("v-1")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].prix").value(10.0));
    }
}

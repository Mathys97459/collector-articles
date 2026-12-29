package shop.collector.articles.categories;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static shop.collector.articles.Jetons.acheteur;
import static shop.collector.articles.Jetons.admin;
import static shop.collector.articles.Jetons.vendeur;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Critères d'acceptation de l'US3 (Mathys97459/collector-app#10). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CategorieApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    CategorieRepository categories;

    @BeforeEach
    void viderLaBase() {
        categories.deleteAll();
    }

    private static MockHttpServletRequestBuilder creation(String nom) {
        return post("/api/categories").contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"" + nom + "\"}");
    }

    @Test
    void lAdministrateurCreeUneCategorie() throws Exception {
        mvc.perform(creation("Vinyles").with(admin()))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nom").value("Vinyles"));
    }

    @Test
    void unVendeurOuUnAcheteurEstRefuse() throws Exception {
        mvc.perform(creation("Vinyles").with(vendeur("v-1"))).andExpect(status().isForbidden());
        mvc.perform(creation("Vinyles").with(acheteur("a-1"))).andExpect(status().isForbidden());
    }

    @Test
    void sansJetonLaCreationEstRefusee() throws Exception {
        mvc.perform(creation("Vinyles")).andExpect(status().isUnauthorized());
    }

    @Test
    void leNomEstUniqueSansTenirCompteDeLaCasse() throws Exception {
        mvc.perform(creation("Vinyles").with(admin())).andExpect(status().isCreated());
        mvc.perform(creation(" vinyles ").with(admin())).andExpect(status().isConflict());
    }

    @Test
    void unNomVideEstRefuse() throws Exception {
        mvc.perform(creation(" ").with(admin())).andExpect(status().isBadRequest());
    }

    @Test
    void laListeEstPubliqueEtTrieeParNom() throws Exception {
        mvc.perform(creation("Timbres").with(admin()));
        mvc.perform(creation("Bandes dessinées").with(admin()));

        mvc.perform(get("/api/categories"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].nom").value("Bandes dessinées"))
            .andExpect(jsonPath("$[1].nom").value("Timbres"));
    }
}

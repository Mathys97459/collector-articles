package shop.collector.articles.annonces;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** US4 : un vendeur soumet un article et suit le résultat du contrôle. */
@RestController
@RequestMapping("/api/articles")
public class ArticleController {

    public record NouvelArticle(
        @NotNull UUID categorieId,
        @NotBlank @Size(max = 120) String titre,
        @NotBlank @Size(max = 4000) String description,
        @NotNull @DecimalMin(value = "0.01") @Digits(integer = 8, fraction = 2) BigDecimal prix,
        @NotNull @DecimalMin(value = "0.00") @Digits(integer = 8, fraction = 2) BigDecimal fraisPort,
        @NotEmpty @Size(max = 10) List<@NotBlank @Size(max = 500) @Pattern(regexp = "^https://.+") String> photos) {
    }

    public record NouveauPrix(@NotNull @DecimalMin(value = "0.01") @Digits(integer = 8, fraction = 2) BigDecimal prix) {
    }

    public record ArticleVue(UUID id, UUID categorieId, String titre, String description, BigDecimal prix,
                             BigDecimal fraisPort, List<String> photos, Statut statut, String motifRejet,
                             Instant soumisLe) {
        static ArticleVue de(Article a) {
            return new ArticleVue(a.getId(), a.getCategorieId(), a.getTitre(), a.getDescription(), a.getPrix(),
                a.getFraisPort(), a.getPhotos(), a.getStatut(), a.getMotifRejet(), a.getSoumisLe());
        }
    }

    private final ArticleService service;

    public ArticleController(ArticleService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ArticleVue> soumettre(@AuthenticationPrincipal Jwt jeton, @Valid @RequestBody NouvelArticle a) {
        Article article = service.soumettre(jeton.getSubject(), a.categorieId(), a.titre(), a.description(),
            a.prix(), a.fraisPort(), a.photos());
        return ResponseEntity.created(URI.create("/api/articles/" + article.getId())).body(ArticleVue.de(article));
    }

    @PatchMapping("/{id}/prix")
    public ArticleVue changerPrix(@AuthenticationPrincipal Jwt jeton, @PathVariable UUID id,
                                  @Valid @RequestBody NouveauPrix demande) {
        return ArticleVue.de(service.changerPrix(jeton.getSubject(), id, demande.prix()));
    }

    @GetMapping("/mes-articles")
    public List<ArticleVue> mesArticles(@AuthenticationPrincipal Jwt jeton) {
        return service.mesArticles(jeton.getSubject()).stream().map(ArticleVue::de).toList();
    }
}

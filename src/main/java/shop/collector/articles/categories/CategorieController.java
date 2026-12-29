package shop.collector.articles.categories;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** US3 : l'administrateur crée les catégories ; tout le monde peut les lister. */
@RestController
@RequestMapping("/api/categories")
public class CategorieController {

    public record NouvelleCategorie(@NotBlank @Size(min = 2, max = 80) String nom) {
    }

    public record CategorieVue(UUID id, String nom) {
        static CategorieVue de(Categorie c) {
            return new CategorieVue(c.getId(), c.getNom());
        }
    }

    private final CategorieRepository categories;

    public CategorieController(CategorieRepository categories) {
        this.categories = categories;
    }

    @PostMapping
    @Transactional
    public ResponseEntity<CategorieVue> creer(@Valid @RequestBody NouvelleCategorie demande) {
        if (categories.existsByNomNormalise(Categorie.normaliser(demande.nom()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Une catégorie porte déjà ce nom");
        }
        Categorie categorie = categories.save(new Categorie(demande.nom()));
        return ResponseEntity.created(URI.create("/api/categories/" + categorie.getId()))
            .body(CategorieVue.de(categorie));
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<CategorieVue> lister() {
        return categories.findAllByOrderByNomAsc().stream().map(CategorieVue::de).toList();
    }
}

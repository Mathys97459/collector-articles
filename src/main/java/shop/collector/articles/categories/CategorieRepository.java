package shop.collector.articles.categories;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CategorieRepository extends JpaRepository<Categorie, UUID> {

    boolean existsByNomNormalise(String nomNormalise);

    List<Categorie> findAllByOrderByNomAsc();
}

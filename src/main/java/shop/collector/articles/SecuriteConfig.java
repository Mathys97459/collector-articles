package shop.collector.articles;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

import shop.collector.articles.securite.RolesKeycloak;
import shop.collector.articles.securite.SecuriteCollector;

/** Règles d'accès du service articles. Toute route non listée ici est refusée. */
@Configuration
public class SecuriteConfig {

    @Bean
    SecurityFilterChain filtreSecurite(HttpSecurity http) throws Exception {
        return SecuriteCollector.construire(http, regles -> regles
            .requestMatchers(HttpMethod.GET, "/api/categories").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/categories").hasRole(RolesKeycloak.ADMIN)
            .requestMatchers("/api/articles/**").hasRole(RolesKeycloak.VENDEUR));
    }
}

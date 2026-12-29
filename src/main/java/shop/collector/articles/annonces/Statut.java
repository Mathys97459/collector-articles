package shop.collector.articles.annonces;

/** Cycle de vie d'un article : soumis, puis publié ou rejeté par le contrôle automatique. */
public enum Statut {
    EN_ATTENTE_CONTROLE,
    PUBLIE,
    REJETE
}

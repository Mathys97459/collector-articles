-- US4 : articles soumis par les vendeurs. Les montants sont en euros, avec 2 décimales.
CREATE TABLE article (
    id            UUID          PRIMARY KEY,
    vendeur_id    VARCHAR(64)   NOT NULL,
    categorie_id  UUID          NOT NULL REFERENCES categorie (id),
    titre         VARCHAR(120)  NOT NULL,
    description   VARCHAR(4000) NOT NULL,
    prix          NUMERIC(10, 2) NOT NULL CHECK (prix > 0),
    frais_port    NUMERIC(10, 2) NOT NULL CHECK (frais_port >= 0),
    statut        VARCHAR(30)   NOT NULL,
    motif_rejet   VARCHAR(500),
    soumis_le     TIMESTAMP WITH TIME ZONE NOT NULL,
    modifie_le    TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX article_vendeur ON article (vendeur_id);

CREATE TABLE article_photo (
    article_id UUID         NOT NULL REFERENCES article (id) ON DELETE CASCADE,
    position   INT          NOT NULL,
    url        VARCHAR(500) NOT NULL,
    PRIMARY KEY (article_id, position)
);

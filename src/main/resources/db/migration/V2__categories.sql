-- US3 : catégories d'objets, créées par l'administrateur. Le nom est unique, sans tenir compte de la casse.
CREATE TABLE categorie (
    id          UUID         PRIMARY KEY,
    nom         VARCHAR(80)  NOT NULL,
    nom_normalise VARCHAR(80) NOT NULL UNIQUE,
    cree_le     TIMESTAMP WITH TIME ZONE NOT NULL
);

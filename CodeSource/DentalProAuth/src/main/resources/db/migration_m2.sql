-- =============================================================================
-- Migration incrémentale non destructive pour une base dentalproauthdb existante
-- À exécuter si vous souhaitez conserver vos données actuelles sans DROP TABLE.
-- =============================================================================
USE dentalproauthdb;

-- 1. Support archivage patient (BF-10)
ALTER TABLE patients
    ADD COLUMN IF NOT EXISTS archive BOOLEAN NOT NULL DEFAULT FALSE;

-- 2. Support gestion comptes actifs et rattachement cabinet unique (BF-04 à BF-07)
ALTER TABLE utilisateurs
    ADD COLUMN IF NOT EXISTS id_cabinet BIGINT NULL DEFAULT 1,
    ADD COLUMN IF NOT EXISTS actif BOOLEAN NOT NULL DEFAULT TRUE;

-- 3. Colonnes motif et heure d'arrivée réelle sur rdvs (CA-19 / Page 22)
ALTER TABLE rdvs
    ADD COLUMN IF NOT EXISTS motif VARCHAR(255) NULL,
    ADD COLUMN IF NOT EXISTS arrivee_at DATETIME NULL;

-- 4. Table rappels (Module M15 : Notifications & Rappels)
CREATE TABLE IF NOT EXISTS rappels (
    id_rappel  BIGINT NOT NULL AUTO_INCREMENT,
    id_rdv     BIGINT NOT NULL,
    canal      VARCHAR(30) NOT NULL,
    date_envoi DATETIME NOT NULL,
    envoye     BOOLEAN NOT NULL DEFAULT FALSE,
    message    VARCHAR(500) NOT NULL,
    CONSTRAINT pk_rappels PRIMARY KEY (id_rappel),
    CONSTRAINT fk_rappels_rdv FOREIGN KEY (id_rdv)
        REFERENCES rdvs (id_rdv) ON DELETE CASCADE
);

-- 4. Cabinet unique par défaut si vide (CA-07)
INSERT INTO cabinets (id_cabinet, nom, adresse)
SELECT 1, 'Cabinet Dentaire YOU SMILE — DentalPro', '12 Boulevard Mohammed V, Rabat'
WHERE NOT EXISTS (SELECT 1 FROM cabinets);

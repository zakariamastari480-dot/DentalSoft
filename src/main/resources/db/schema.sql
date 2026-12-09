-- ============================================================================
-- Création et sélection de la base de données DentalPro
-- ============================================================================
CREATE DATABASE IF NOT EXISTS dentalpro
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE dentalpro;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS historique_administratif;
DROP TABLE IF EXISTS dossier_antecedent;
DROP TABLE IF EXISTS paiement;
DROP TABLE IF EXISTS facture;
DROP TABLE IF EXISTS certificat;
DROP TABLE IF EXISTS prescription;
DROP TABLE IF EXISTS ordonnance;
DROP TABLE IF EXISTS medicament;
DROP TABLE IF EXISTS fournisseur;
DROP TABLE IF EXISTS dent;
DROP TABLE IF EXISTS acte_realise;
DROP TABLE IF EXISTS consultation;
DROP TABLE IF EXISTS acte;
DROP TABLE IF EXISTS document_medical;
DROP TABLE IF EXISTS documents;
DROP TABLE IF EXISTS antecedent;
DROP TABLE IF EXISTS antecedents;
DROP TABLE IF EXISTS dossiers_medicaux;
DROP TABLE IF EXISTS rappel;
DROP TABLE IF EXISTS rdv;
DROP TABLE IF EXISTS utilisateur;
DROP TABLE IF EXISTS cabinet;
DROP TABLE IF EXISTS patients;
DROP TABLE IF EXISTS mutuelles;

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================================
-- 1. Mutuelles
-- ============================================================================
CREATE TABLE IF NOT EXISTS mutuelles (
                                         id_mutuelle     BIGINT        NOT NULL AUTO_INCREMENT,
                                         nom             VARCHAR(100)  NOT NULL,
                                         taux_couverture DECIMAL(5,2)  NOT NULL,
                                         CONSTRAINT pk_mutuelles PRIMARY KEY (id_mutuelle),
                                         CONSTRAINT chk_mutuelles_taux CHECK (taux_couverture BETWEEN 0 AND 100)
);

INSERT INTO mutuelles (nom, taux_couverture) VALUES
                                                 ('CNOPS', 80.00),
                                                 ('CNSS', 70.00),
                                                 ('AXA Assurance', 60.00);

-- ============================================================================
-- 2. Patients
-- ============================================================================
CREATE TABLE IF NOT EXISTS patients (
                                        id_patient                BIGINT       NOT NULL AUTO_INCREMENT,
                                        cin                       VARCHAR(20)  NULL,
                                        nom                       VARCHAR(100) NOT NULL,
                                        prenom                    VARCHAR(100) NOT NULL,
                                        date_naissance            DATE         NOT NULL,
                                        sexe                      VARCHAR(20)  NULL,
                                        adresse                   VARCHAR(255) NULL,
                                        telephone                 VARCHAR(20)  NULL,
                                        email                     VARCHAR(150) NULL,
                                        profession                VARCHAR(100) NULL,
                                        groupe_sanguin            VARCHAR(20)  NOT NULL DEFAULT 'INCONNU',
                                        numero_assurance          VARCHAR(50)  NULL,
                                        contact_urgence_nom       VARCHAR(100) NULL,
                                        contact_urgence_telephone VARCHAR(20)  NULL,
                                        archive                   BOOLEAN      NOT NULL DEFAULT FALSE,
                                        date_archivage            DATETIME     NULL,
                                        id_mutuelle               BIGINT       NULL,
                                        CONSTRAINT pk_patients PRIMARY KEY (id_patient),
                                        CONSTRAINT fk_patients_mutuelle FOREIGN KEY (id_mutuelle)
                                            REFERENCES mutuelles(id_mutuelle) ON DELETE SET NULL
);

INSERT INTO patients (nom, prenom, date_naissance, sexe, email, telephone, id_mutuelle) VALUES
                                                                                            ('Kawab',  'Hind',  '2001-05-20', 'FEMME', 'hind@mail.com',  '0612345678', 1),
                                                                                            ('Alaoui', 'Omar',  '1998-03-14', 'HOMME', NULL,             '0661234567', 2),
                                                                                            ('Benani', 'Amina', '1990-11-02', 'FEMME', 'amina@mail.com', NULL,         3);

-- ============================================================================
-- 3. Cabinet, Utilisateurs, Rendez-vous et Rappels
-- ============================================================================
CREATE TABLE IF NOT EXISTS cabinet (
                                       id_cabinet BIGINT       NOT NULL AUTO_INCREMENT,
                                       nom        VARCHAR(100) NOT NULL,
                                       adresse    VARCHAR(255) NOT NULL,
                                       CONSTRAINT pk_cabinet PRIMARY KEY (id_cabinet)
);

CREATE TABLE IF NOT EXISTS utilisateur (
                                           id_utilisateur BIGINT                                NOT NULL AUTO_INCREMENT,
                                           nom            VARCHAR(100)                         NOT NULL,
                                           email          VARCHAR(150)                         NOT NULL UNIQUE,
                                           mot_de_passe   VARCHAR(255)                         NOT NULL,
                                           role           ENUM('ADMIN', 'MEDECIN', 'SECRETAIRE') NOT NULL,
                                           id_cabinet     BIGINT                               NULL,
                                           CONSTRAINT pk_utilisateur PRIMARY KEY (id_utilisateur),
                                           CONSTRAINT fk_user_cabinet FOREIGN KEY (id_cabinet)
                                               REFERENCES cabinet(id_cabinet) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS rdv (
                                   id_rdv     BIGINT      NOT NULL AUTO_INCREMENT,
                                   date_heure DATETIME    NOT NULL,
                                   statut     VARCHAR(50) NOT NULL DEFAULT 'CONFIRME',
                                   id_patient BIGINT      NOT NULL,
                                   id_medecin BIGINT      NOT NULL,
                                   CONSTRAINT pk_rdv PRIMARY KEY (id_rdv),
                                   CONSTRAINT fk_rdv_patient FOREIGN KEY (id_patient)
                                       REFERENCES patients(id_patient) ON DELETE CASCADE,
                                   CONSTRAINT fk_rdv_medecin FOREIGN KEY (id_medecin)
                                       REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS rappel (
                                      id_rappel   BIGINT      NOT NULL AUTO_INCREMENT,
                                      date_envoi  DATETIME    NOT NULL,
                                      type_rappel VARCHAR(50) NOT NULL,
                                      id_rdv      BIGINT      NOT NULL,
                                      CONSTRAINT pk_rappel PRIMARY KEY (id_rappel),
                                      CONSTRAINT fk_rappel_rdv FOREIGN KEY (id_rdv)
                                          REFERENCES rdv(id_rdv) ON DELETE CASCADE
);

-- ============================================================================
-- 4. Dossiers médicaux, Antécédents, Documents et Historique administratif
-- ============================================================================
CREATE TABLE IF NOT EXISTS dossiers_medicaux (
                                                 id_dossier           BIGINT       NOT NULL AUTO_INCREMENT,
                                                 id_patient           BIGINT       NOT NULL,
                                                 numero_dossier       VARCHAR(30)  NULL,
                                                 medecin_traitant     VARCHAR(100) NULL,
                                                 date_creation        DATE         NOT NULL,
                                                 date_derniere_maj    DATETIME     NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                                 CONSTRAINT pk_dossiers_medicaux PRIMARY KEY (id_dossier),
                                                 CONSTRAINT uq_dossier_patient   UNIQUE (id_patient),
                                                 CONSTRAINT fk_dossier_patient   FOREIGN KEY (id_patient)
                                                     REFERENCES patients(id_patient) ON DELETE CASCADE
);

INSERT INTO dossiers_medicaux (id_patient, numero_dossier, date_creation)
SELECT id_patient, CONCAT('DM-', LPAD(id_patient, 6, '0')), CURDATE()
FROM patients
WHERE id_patient NOT IN (SELECT id_patient FROM dossiers_medicaux);

CREATE TABLE IF NOT EXISTS antecedents (
                                           id_antecedent BIGINT       NOT NULL AUTO_INCREMENT,
                                           id_dossier    BIGINT       NULL,
                                           code          VARCHAR(20)  NULL,
                                           type          VARCHAR(30)  NOT NULL DEFAULT 'AUTRE',
                                           libelle       VARCHAR(200) NULL,
                                           description   TEXT         NOT NULL,
                                           priorite      VARCHAR(20)  NOT NULL DEFAULT 'MOYENNE',
                                           actif         BOOLEAN      NOT NULL DEFAULT TRUE,
                                           CONSTRAINT pk_antecedents PRIMARY KEY (id_antecedent),
                                           CONSTRAINT fk_antecedents_dossier FOREIGN KEY (id_dossier)
                                               REFERENCES dossiers_medicaux(id_dossier) ON DELETE CASCADE
);

INSERT INTO antecedents (id_dossier, code, type, libelle, description, priorite, actif) VALUES
                                                                                            (NULL, 'ANT-001', 'ALLERGIE',    'Allergie pénicilline',      'Allergie à la pénicilline / amoxicilline',               'HAUTE',   TRUE),
                                                                                            (NULL, 'ANT-002', 'ALLERGIE',    'Allergie latex / anesth.',  'Allergie au latex ou anesthésiques locaux',               'HAUTE',   TRUE),
                                                                                            (NULL, 'ANT-003', 'MEDICAL',     'Diabète',                   'Diabète (type 1 ou type 2)',                            'MOYENNE', TRUE),
                                                                                            (NULL, 'ANT-004', 'MEDICAL',     'Hypertension artérielle',   'Hypertension artérielle',                               'MOYENNE', TRUE),
                                                                                            (NULL, 'ANT-005', 'MEDICAL',     'Anticoagulants',            'Troubles de la coagulation / anticoagulants',            'HAUTE',   TRUE),
                                                                                            (NULL, 'ANT-006', 'CHIRURGICAL', 'Chirurgie maxillo-faciale', 'Extraction dentaire ou chirurgie maxillo-faciale ant.', 'FAIBLE',  TRUE),
                                                                                            (NULL, 'ANT-007', 'DENTAIRE',    'Bruxisme nocturne',         'Bruxisme nocturne / grincement des dents',              'MOYENNE', TRUE),
                                                                                            (NULL, 'ANT-008', 'DENTAIRE',    'Sensibilité / parodontite', 'Sensibilité dentinaire sévère ou parodontite',          'MOYENNE', TRUE);

CREATE TABLE IF NOT EXISTS dossier_antecedent (
                                                  id_dossier_antecedent BIGINT       NOT NULL AUTO_INCREMENT,
                                                  id_dossier            BIGINT       NOT NULL,
                                                  id_antecedent         BIGINT       NOT NULL,
                                                  niveau_risque         VARCHAR(20)  NOT NULL DEFAULT 'MODERE',
                                                  commentaire           TEXT         NULL,
                                                  date_ajout            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                                  CONSTRAINT pk_dossier_antecedent PRIMARY KEY (id_dossier_antecedent),
                                                  CONSTRAINT uq_dossier_antecedent_pair UNIQUE (id_dossier, id_antecedent),
                                                  CONSTRAINT fk_da_dossier FOREIGN KEY (id_dossier)
                                                      REFERENCES dossiers_medicaux(id_dossier) ON DELETE CASCADE,
                                                  CONSTRAINT fk_da_antecedent FOREIGN KEY (id_antecedent)
                                                      REFERENCES antecedents(id_antecedent) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS documents (
                                         id_document    BIGINT       NOT NULL AUTO_INCREMENT,
                                         id_dossier     BIGINT       NOT NULL,
                                         type           VARCHAR(50)  NOT NULL DEFAULT 'AUTRE',
                                         nom_fichier    VARCHAR(255) NOT NULL,
                                         chemin_fichier VARCHAR(500) NOT NULL,
                                         date_ajout     DATE         NOT NULL,
                                         CONSTRAINT pk_documents PRIMARY KEY (id_document),
                                         CONSTRAINT fk_documents_dossier FOREIGN KEY (id_dossier)
                                             REFERENCES dossiers_medicaux(id_dossier) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS historique_administratif (
                                                        id_historique BIGINT       NOT NULL AUTO_INCREMENT,
                                                        id_patient    BIGINT       NOT NULL,
                                                        action        VARCHAR(50)  NOT NULL,
                                                        details       VARCHAR(500) NOT NULL,
                                                        auteur_role   VARCHAR(20)  NOT NULL,
                                                        date_action   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                                        CONSTRAINT pk_historique_admin PRIMARY KEY (id_historique),
                                                        CONSTRAINT fk_hist_patient FOREIGN KEY (id_patient)
                                                            REFERENCES patients(id_patient) ON DELETE CASCADE
);

-- ============================================================================
-- 5. Actes, Consultations, Actes réalisés et Odontogramme
-- ============================================================================
CREATE TABLE IF NOT EXISTS acte (
                                    id_acte   BIGINT        NOT NULL AUTO_INCREMENT,
                                    nom_acte  VARCHAR(100)  NOT NULL,
                                    categorie VARCHAR(100)  NULL,
                                    prix_base DECIMAL(10,2) NOT NULL,
                                    CONSTRAINT pk_acte PRIMARY KEY (id_acte)
);

CREATE TABLE IF NOT EXISTS consultation (
                                            id_consultation BIGINT NOT NULL AUTO_INCREMENT,
                                            id_rdv          BIGINT NOT NULL,
                                            notes           TEXT   NULL,
                                            diagnostic      TEXT   NULL,
                                            CONSTRAINT pk_consultation PRIMARY KEY (id_consultation),
                                            CONSTRAINT fk_consultation_rdv FOREIGN KEY (id_rdv)
                                                REFERENCES rdv(id_rdv) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS acte_realise (
                                            id_acte_realise BIGINT        NOT NULL AUTO_INCREMENT,
                                            id_consultation BIGINT        NOT NULL,
                                            id_acte         BIGINT        NOT NULL,
                                            prix_patient    DECIMAL(10,2) NOT NULL,
                                            remise          DECIMAL(5,2)  DEFAULT 0.00,
                                            CONSTRAINT pk_acte_realise PRIMARY KEY (id_acte_realise),
                                            CONSTRAINT fk_ar_consultation FOREIGN KEY (id_consultation)
                                                REFERENCES consultation(id_consultation) ON DELETE CASCADE,
                                            CONSTRAINT fk_ar_acte FOREIGN KEY (id_acte)
                                                REFERENCES acte(id_acte) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS dent (
                                    id_dent     BIGINT       NOT NULL AUTO_INCREMENT,
                                    id_patient  BIGINT       NOT NULL,
                                    numero_dent INT          NOT NULL,
                                    etat        VARCHAR(100) NULL,
                                    remarque    TEXT         NULL,
                                    CONSTRAINT pk_dent PRIMARY KEY (id_dent),
                                    CONSTRAINT fk_dent_patient FOREIGN KEY (id_patient)
                                        REFERENCES patients(id_patient) ON DELETE CASCADE
);

-- ============================================================================
-- 6. Fournisseurs, Médicaments, Ordonnances, Prescriptions et Certificats
-- ============================================================================
CREATE TABLE IF NOT EXISTS fournisseur (
                                           id_fournisseur BIGINT       NOT NULL AUTO_INCREMENT,
                                           nom            VARCHAR(100) NOT NULL,
                                           telephone      VARCHAR(20)  NULL,
                                           CONSTRAINT pk_fournisseur PRIMARY KEY (id_fournisseur)
);

CREATE TABLE IF NOT EXISTS medicament (
                                          id_medicament  BIGINT       NOT NULL AUTO_INCREMENT,
                                          nom_medicament VARCHAR(100) NOT NULL,
                                          id_fournisseur BIGINT       NULL,
                                          CONSTRAINT pk_medicament PRIMARY KEY (id_medicament),
                                          CONSTRAINT fk_med_fournisseur FOREIGN KEY (id_fournisseur)
                                              REFERENCES fournisseur(id_fournisseur) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS ordonnance (
                                          id_ordonnance     BIGINT NOT NULL AUTO_INCREMENT,
                                          id_consultation   BIGINT NOT NULL,
                                          date_prescription DATE   NOT NULL,
                                          CONSTRAINT pk_ordonnance PRIMARY KEY (id_ordonnance),
                                          CONSTRAINT fk_ord_consultation FOREIGN KEY (id_consultation)
                                              REFERENCES consultation(id_consultation) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS prescription (
                                            id_prescription BIGINT       NOT NULL AUTO_INCREMENT,
                                            id_ordonnance   BIGINT       NOT NULL,
                                            id_medicament   BIGINT       NOT NULL,
                                            posologie       VARCHAR(255) NOT NULL,
                                            CONSTRAINT pk_prescription PRIMARY KEY (id_prescription),
                                            CONSTRAINT fk_presc_ord FOREIGN KEY (id_ordonnance)
                                                REFERENCES ordonnance(id_ordonnance) ON DELETE CASCADE,
                                            CONSTRAINT fk_presc_med FOREIGN KEY (id_medicament)
                                                REFERENCES medicament(id_medicament) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS certificat (
                                          id_certificat   BIGINT       NOT NULL AUTO_INCREMENT,
                                          id_consultation BIGINT       NOT NULL,
                                          type_certificat VARCHAR(100) NOT NULL,
                                          nombre_jours    INT          NOT NULL,
                                          date_emission   DATE         NOT NULL,
                                          CONSTRAINT pk_certificat PRIMARY KEY (id_certificat),
                                          CONSTRAINT fk_cert_consultation FOREIGN KEY (id_consultation)
                                              REFERENCES consultation(id_consultation) ON DELETE CASCADE
);

-- ============================================================================
-- 7. Facturation et Paiements
-- ============================================================================
CREATE TABLE IF NOT EXISTS facture (
                                       id_facture       BIGINT        NOT NULL AUTO_INCREMENT,
                                       id_consultation  BIGINT        NOT NULL,
                                       montant_total    DECIMAL(10,2) NOT NULL,
                                       montant_mutuelle DECIMAL(10,2) DEFAULT 0.00,
                                       reste_a_payer    DECIMAL(10,2) NOT NULL,
                                       statut           VARCHAR(50)   NOT NULL DEFAULT 'IMPAYEE',
                                       CONSTRAINT pk_facture PRIMARY KEY (id_facture),
                                       CONSTRAINT fk_facture_consultation FOREIGN KEY (id_consultation)
                                           REFERENCES consultation(id_consultation) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS paiement (
                                        id_paiement   BIGINT        NOT NULL AUTO_INCREMENT,
                                        id_facture    BIGINT        NOT NULL,
                                        montant_paye  DECIMAL(10,2) NOT NULL,
                                        mode_paiement VARCHAR(50)   NOT NULL,
                                        date_paiement DATETIME      NOT NULL,
                                        CONSTRAINT pk_paiement PRIMARY KEY (id_paiement),
                                        CONSTRAINT fk_paiement_facture FOREIGN KEY (id_facture)
                                            REFERENCES facture(id_facture) ON DELETE CASCADE
);
USE dentalpro;
DELETE FROM antecedents WHERE id_antecedent > 0;
INSERT INTO antecedents (id_dossier, code, type, libelle, description, priorite, actif) VALUES
                                                                                            (NULL, 'ANT-001', 'ALLERGIE', 'Allergie pénicilline',     'Allergie à la pénicilline / amoxicilline',      'HAUTE',   TRUE),
                                                                                            (NULL, 'ANT-002', 'ALLERGIE', 'Allergie latex / anesth.', 'Allergie au latex ou anesthésiques locaux',      'HAUTE',   TRUE),
                                                                                            (NULL, 'ANT-003', 'AUTRE',    'Diabète',                  'Diabète (type 1 ou type 2)',                   'MOYENNE', TRUE),
                                                                                            (NULL, 'ANT-004', 'AUTRE',    'Hypertension artérielle',  'Hypertension artérielle',                      'MOYENNE', TRUE),
                                                                                            (NULL, 'ANT-005', 'AUTRE',    'Anticoagulants',           'Troubles de la coagulation / anticoagulants',   'HAUTE',   TRUE);
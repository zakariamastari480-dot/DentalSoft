<<<<<<< HEAD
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
=======
-- =============================================================================
-- DentalSoft-G2 (DentalPro) — Schéma SQL Complet (MySQL 8.4)
-- Basé sur le starter DentalProAuth + Diagramme de Classes Complet (Modules 1 à 5)
-- =============================================================================

CREATE SCHEMA IF NOT EXISTS dentalProAuthDB
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE dentalProAuthDB;

-- Suppression dans l'ordre inverse des dépendances de clés étrangères.
DROP TABLE IF EXISTS paiements;
DROP TABLE IF EXISTS factures;
DROP TABLE IF EXISTS charges;
DROP TABLE IF EXISTS prescriptions;
DROP TABLE IF EXISTS ordonnances;
DROP TABLE IF EXISTS certificats;
DROP TABLE IF EXISTS fournisseur_medicaments;
DROP TABLE IF EXISTS medicaments;
DROP TABLE IF EXISTS fournisseurs;
DROP TABLE IF EXISTS interventions;
DROP TABLE IF EXISTS actes;
DROP TABLE IF EXISTS dents;
DROP TABLE IF EXISTS consultations;
DROP TABLE IF EXISTS rappels;
DROP TABLE IF EXISTS rdvs;
DROP TABLE IF EXISTS indisponibilites;
DROP TABLE IF EXISTS documents;
DROP TABLE IF EXISTS dossier_antecedents;
DROP TABLE IF EXISTS patient_antecedents;
DROP TABLE IF EXISTS antecedents;
DROP TABLE IF EXISTS dossiers_medicaux;
DROP TABLE IF EXISTS medecins;
DROP TABLE IF EXISTS secretaires;
DROP TABLE IF EXISTS staff;
DROP TABLE IF EXISTS administrateurs;
DROP TABLE IF EXISTS role_privileges;
DROP TABLE IF EXISTS utilisateur_roles;
DROP TABLE IF EXISTS privileges;
DROP TABLE IF EXISTS utilisateurs;
DROP TABLE IF EXISTS roles;
DROP TABLE IF EXISTS cabinets;
DROP TABLE IF EXISTS patients;
DROP TABLE IF EXISTS mutuelles;

-- =============================================================================
-- MODULE 1 : PATIENTS, MUTUELLES & DOSSIER MÉDICAL (Hind)
-- =============================================================================

CREATE TABLE mutuelles (
    id_mutuelle     BIGINT NOT NULL AUTO_INCREMENT,
    nom             VARCHAR(150) NOT NULL,
    code            VARCHAR(50) NOT NULL,
    taux_couverture DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    CONSTRAINT pk_mutuelles PRIMARY KEY (id_mutuelle),
    CONSTRAINT uk_mutuelles_code UNIQUE (code),
    CONSTRAINT chk_mutuelles_taux CHECK (taux_couverture >= 0 AND taux_couverture <= 100)
);

-- Structure SQL correspondant à la classe Patient (compatible starter + diagramme).
CREATE TABLE patients (
    id_patient                 BIGINT NOT NULL AUTO_INCREMENT,
    code_patient               VARCHAR(40),
    nom                        VARCHAR(100) NOT NULL,
    prenom                     VARCHAR(100),
    age                        INT,
    date_naissance             DATE,
    sexe                       ENUM('Homme', 'Femme'),
    cin                        VARCHAR(30),
    telephone                  VARCHAR(30),
    email                      VARCHAR(190),
    adresse                    VARCHAR(255),
    profession                 VARCHAR(120),
    groupe_sanguin             ENUM(
        'A_POSITIF', 'A_NEGATIF',
        'B_POSITIF', 'B_NEGATIF',
        'AB_POSITIF', 'AB_NEGATIF',
        'O_POSITIF', 'O_NEGATIF',
        'INCONNU'
    ) NOT NULL DEFAULT 'INCONNU',
    mutuelle                   VARCHAR(150),
    id_mutuelle                BIGINT,
    numero_assurance           VARCHAR(100),
    contact_urgence_nom        VARCHAR(200),
    contact_urgence_telephone  VARCHAR(30),
    archive                    BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_patients PRIMARY KEY (id_patient),
    CONSTRAINT uk_patients_code UNIQUE (code_patient),
    CONSTRAINT uk_patients_cin UNIQUE (cin),
    CONSTRAINT uk_patients_email UNIQUE (email),
    CONSTRAINT chk_patients_age CHECK (age IS NULL OR age BETWEEN 0 AND 130),
    CONSTRAINT fk_patients_mutuelle
        FOREIGN KEY (id_mutuelle)
        REFERENCES mutuelles (id_mutuelle)
        ON DELETE SET NULL
);

CREATE INDEX idx_patients_nom_prenom ON patients (nom, prenom);
CREATE INDEX idx_patients_telephone ON patients (telephone);
CREATE INDEX idx_patients_mutuelle ON patients (id_mutuelle);

-- =============================================================================
-- MODULE 2 : AUTH, COMPTES, CABINET & RDV (Fatima)
-- =============================================================================

CREATE TABLE cabinets (
    id_cabinet        BIGINT NOT NULL AUTO_INCREMENT,
    nom               VARCHAR(150) NOT NULL,
    adresse           VARCHAR(255),
    telephone         VARCHAR(30),
    email             VARCHAR(190),
    ice               VARCHAR(50),
    cabinet_unique_v1 BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_cabinets PRIMARY KEY (id_cabinet),
    CONSTRAINT uk_cabinets_ice UNIQUE (ice)
);

-- Rôles applicatifs correspondant à l'énumération RoleType + champ code du diagramme.
CREATE TABLE roles (
    id_role BIGINT NOT NULL AUTO_INCREMENT,
    code    VARCHAR(50),
    libelle VARCHAR(100) NOT NULL,
    type    ENUM('ADMIN', 'MEDECIN', 'SECRETAIRE') NOT NULL,
    CONSTRAINT pk_roles PRIMARY KEY (id_role),
    CONSTRAINT uk_roles_code UNIQUE (code),
    CONSTRAINT uk_roles_libelle UNIQUE (libelle),
    CONSTRAINT uk_roles_type UNIQUE (type)
);

-- Privilèges unitaires utilisés par le service d'autorisation.
CREATE TABLE privileges (
    id_privilege BIGINT NOT NULL AUTO_INCREMENT,
    code         VARCHAR(100) NOT NULL,
    libelle      VARCHAR(150) NOT NULL,
    CONSTRAINT pk_privileges PRIMARY KEY (id_privilege),
    CONSTRAINT uk_privileges_code UNIQUE (code)
);

-- Informations communes de la classe Utilisateur.
CREATE TABLE utilisateurs (
    id_utilisateur  BIGINT NOT NULL AUTO_INCREMENT,
    id_cabinet      BIGINT,
    nom             VARCHAR(100) NOT NULL,
    prenom          VARCHAR(100) NOT NULL,
    email           VARCHAR(190) NOT NULL,
    adresse         VARCHAR(255),
    cin             VARCHAR(30),
    tel             VARCHAR(30),
    sexe            ENUM('Homme', 'Femme'),
    login           VARCHAR(60) NOT NULL,
    mot_de_passe    VARCHAR(255) NOT NULL,
    actif           BOOLEAN NOT NULL DEFAULT TRUE,
    last_login_date DATETIME,
    date_naissance  DATE,
    avatar          VARCHAR(500),
    CONSTRAINT pk_utilisateurs PRIMARY KEY (id_utilisateur),
    CONSTRAINT uk_utilisateurs_email UNIQUE (email),
    CONSTRAINT uk_utilisateurs_login UNIQUE (login),
    CONSTRAINT uk_utilisateurs_cin UNIQUE (cin),
    CONSTRAINT fk_utilisateurs_cabinet
        FOREIGN KEY (id_cabinet)
        REFERENCES cabinets (id_cabinet)
        ON DELETE SET NULL
);

-- Employés opérationnels du cabinet. Un administrateur n'est pas un membre du staff.
CREATE TABLE staff (
    id_utilisateur   BIGINT NOT NULL,
    salaire          DECIMAL(12, 2),
    prime            DECIMAL(12, 2),
    date_recrutement DATE,
    solde_conge      INT NOT NULL DEFAULT 0,
    matricule        VARCHAR(40) NOT NULL,
    fonction         VARCHAR(120),
    actif            BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_staff PRIMARY KEY (id_utilisateur),
    CONSTRAINT uk_staff_matricule UNIQUE (matricule),
    CONSTRAINT fk_staff_utilisateur
        FOREIGN KEY (id_utilisateur)
        REFERENCES utilisateurs (id_utilisateur)
        ON DELETE CASCADE
);

CREATE TABLE medecins (
    id_utilisateur BIGINT NOT NULL,
    specialite     VARCHAR(150) NOT NULL,
    numero_ordre   VARCHAR(80) NOT NULL,
    grade          VARCHAR(100),
    CONSTRAINT pk_medecins PRIMARY KEY (id_utilisateur),
    CONSTRAINT uk_medecins_numero_ordre UNIQUE (numero_ordre),
    CONSTRAINT fk_medecins_staff
        FOREIGN KEY (id_utilisateur)
        REFERENCES staff (id_utilisateur)
        ON DELETE CASCADE
);

CREATE TABLE secretaires (
    id_utilisateur BIGINT NOT NULL,
    poste          VARCHAR(120) NOT NULL,
    niveau_etude   VARCHAR(120),
    langues        VARCHAR(255),
    CONSTRAINT pk_secretaires PRIMARY KEY (id_utilisateur),
    CONSTRAINT fk_secretaires_staff
        FOREIGN KEY (id_utilisateur)
        REFERENCES staff (id_utilisateur)
        ON DELETE CASCADE
);

-- Profil technique de l'administrateur, directement rattaché à Utilisateur.
CREATE TABLE administrateurs (
    id_utilisateur           BIGINT NOT NULL,
    niveau_acces             VARCHAR(80) NOT NULL,
    perimetre_administration VARCHAR(255),
    date_nomination          DATE,
    CONSTRAINT pk_administrateurs PRIMARY KEY (id_utilisateur),
    CONSTRAINT fk_administrateurs_utilisateur
        FOREIGN KEY (id_utilisateur)
        REFERENCES utilisateurs (id_utilisateur)
        ON DELETE CASCADE
);

CREATE TABLE utilisateur_roles (
    id_utilisateur BIGINT NOT NULL,
    id_role        BIGINT NOT NULL,
    CONSTRAINT pk_utilisateur_roles PRIMARY KEY (id_utilisateur, id_role),
    CONSTRAINT fk_utilisateur_roles_utilisateur
        FOREIGN KEY (id_utilisateur)
        REFERENCES utilisateurs (id_utilisateur)
        ON DELETE CASCADE,
    CONSTRAINT fk_utilisateur_roles_role
        FOREIGN KEY (id_role)
        REFERENCES roles (id_role)
        ON DELETE CASCADE
);

CREATE TABLE role_privileges (
    id_role      BIGINT NOT NULL,
    id_privilege BIGINT NOT NULL,
    CONSTRAINT pk_role_privileges PRIMARY KEY (id_role, id_privilege),
    CONSTRAINT fk_role_privileges_role
        FOREIGN KEY (id_role)
        REFERENCES roles (id_role)
        ON DELETE CASCADE,
    CONSTRAINT fk_role_privileges_privilege
        FOREIGN KEY (id_privilege)
        REFERENCES privileges (id_privilege)
        ON DELETE CASCADE
);

CREATE INDEX idx_utilisateurs_nom ON utilisateurs (nom, prenom);
CREATE INDEX idx_utilisateurs_cabinet ON utilisateurs (id_cabinet);
CREATE INDEX idx_utilisateur_roles_role ON utilisateur_roles (id_role);
CREATE INDEX idx_role_privileges_privilege ON role_privileges (id_privilege);

-- Indisponibilités déclarées par un médecin (Medecin 1 -- * Indisponibilite).
CREATE TABLE indisponibilites (
    id_indisponibilite BIGINT NOT NULL AUTO_INCREMENT,
    id_medecin         BIGINT NOT NULL,
    date_heure_debut   DATETIME NOT NULL,
    date_heure_fin     DATETIME NOT NULL,
    motif              VARCHAR(255),
    CONSTRAINT pk_indisponibilites PRIMARY KEY (id_indisponibilite),
    CONSTRAINT chk_indisponibilites_dates CHECK (date_heure_fin > date_heure_debut),
    CONSTRAINT fk_indisponibilites_medecin
        FOREIGN KEY (id_medecin)
        REFERENCES medecins (id_utilisateur)
        ON DELETE CASCADE
);

CREATE INDEX idx_indisponibilites_medecin_dates
    ON indisponibilites (id_medecin, date_heure_debut, date_heure_fin);

-- Rendez-vous (Patient 1 -- * RDV, Medecin 1 -- * RDV, Secretaire 0..1 -- * RDV).
CREATE TABLE rdvs (
    id_rdv              BIGINT NOT NULL AUTO_INCREMENT,
    id_patient          BIGINT NOT NULL,
    id_medecin          BIGINT NOT NULL,
    id_secretaire       BIGINT,
    date_heure_debut    DATETIME NOT NULL,
    date_heure_fin      DATETIME NOT NULL,
    statut              ENUM(
        'PLANIFIE',
        'CONFIRME',
        'ARRIVE',
        'EN_COURS',
        'TERMINE',
        'ABSENT',
        'ANNULE'
    ) NOT NULL DEFAULT 'PLANIFIE',
    numero_file_attente INT,
    motif               VARCHAR(255),
    CONSTRAINT pk_rdvs PRIMARY KEY (id_rdv),
    CONSTRAINT chk_rdvs_dates CHECK (date_heure_fin > date_heure_debut),
    CONSTRAINT fk_rdvs_patient
        FOREIGN KEY (id_patient)
        REFERENCES patients (id_patient)
        ON DELETE CASCADE,
    CONSTRAINT fk_rdvs_medecin
        FOREIGN KEY (id_medecin)
        REFERENCES medecins (id_utilisateur)
        ON DELETE RESTRICT,
    CONSTRAINT fk_rdvs_secretaire
        FOREIGN KEY (id_secretaire)
        REFERENCES secretaires (id_utilisateur)
        ON DELETE SET NULL
);

CREATE INDEX idx_rdvs_patient ON rdvs (id_patient);
CREATE INDEX idx_rdvs_medecin_dates ON rdvs (id_medecin, date_heure_debut, date_heure_fin);
CREATE INDEX idx_rdvs_statut ON rdvs (statut);

-- Rappels générés pour un RDV (RDV 1 -- * Rappel).
CREATE TABLE rappels (
    id_rappel  BIGINT NOT NULL AUTO_INCREMENT,
    id_rdv     BIGINT NOT NULL,
    canal      VARCHAR(50) NOT NULL,
    date_envoi DATETIME NOT NULL,
    envoye     BOOLEAN NOT NULL DEFAULT FALSE,
    message    TEXT,
    CONSTRAINT pk_rappels PRIMARY KEY (id_rappel),
    CONSTRAINT fk_rappels_rdv
        FOREIGN KEY (id_rdv)
        REFERENCES rdvs (id_rdv)
        ON DELETE CASCADE
);

CREATE INDEX idx_rappels_rdv ON rappels (id_rdv);

-- =============================================================================
-- SUITE MODULE 1 : DOSSIER MÉDICAL, ANTÉCÉDENTS & DOCUMENTS
-- =============================================================================

-- Relation un-à-un : un patient possède au maximum un dossier médical.
CREATE TABLE dossiers_medicaux (
    id_dossier                BIGINT NOT NULL AUTO_INCREMENT,
    numero_dossier            VARCHAR(30) NOT NULL,
    reference                 VARCHAR(30) GENERATED ALWAYS AS (numero_dossier) VIRTUAL,
    id_patient                BIGINT NOT NULL,
    id_medecin_createur       BIGINT,
    date_creation             DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_derniere_mise_a_jour DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    notes_generales           TEXT,
    CONSTRAINT pk_dossiers_medicaux PRIMARY KEY (id_dossier),
    CONSTRAINT uk_dossiers_medicaux_numero UNIQUE (numero_dossier),
    CONSTRAINT uk_dossiers_medicaux_patient UNIQUE (id_patient),
    CONSTRAINT fk_dossiers_medicaux_patient
        FOREIGN KEY (id_patient)
        REFERENCES patients (id_patient)
        ON DELETE CASCADE,
    CONSTRAINT fk_dossiers_medicaux_medecin
        FOREIGN KEY (id_medecin_createur)
        REFERENCES utilisateurs (id_utilisateur)
        ON DELETE SET NULL
);

-- Référentiel des antécédents (compatible starter `type` + diagramme `categorie`).
CREATE TABLE antecedents (
    id_antecedent BIGINT NOT NULL AUTO_INCREMENT,
    code          VARCHAR(80) NOT NULL,
    type          ENUM(
        'CONTRE_INDICATION',
        'ALLERGIE',
        'MALADIE_CHRONIQUE',
        'MALADIE_HEREDITAIRE',
        'TRAITEMENT_EN_COURS',
        'CHIRURGIE_ANTERIEURE',
        'HABITUDE_A_RISQUE',
        'AUTRE'
    ) NOT NULL,
    categorie     VARCHAR(100),
    libelle       VARCHAR(200) NOT NULL,
    description   VARCHAR(500),
    priorite      ENUM('CRITIQUE', 'ELEVEE', 'MOYENNE', 'FAIBLE') NOT NULL DEFAULT 'MOYENNE',
    actif         BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_antecedents PRIMARY KEY (id_antecedent),
    CONSTRAINT uk_antecedents_code UNIQUE (code)
);

-- Association starter Patient <-> Antecedent.
CREATE TABLE patient_antecedents (
    id_patient    BIGINT NOT NULL,
    id_antecedent BIGINT NOT NULL,
    CONSTRAINT pk_patient_antecedents PRIMARY KEY (id_patient, id_antecedent),
    CONSTRAINT fk_patient_antecedents_patient
        FOREIGN KEY (id_patient)
        REFERENCES patients (id_patient)
        ON DELETE CASCADE,
    CONSTRAINT fk_patient_antecedents_antecedent
        FOREIGN KEY (id_antecedent)
        REFERENCES antecedents (id_antecedent)
        ON DELETE CASCADE
);

-- Association enrichie DossierMedical <-> Antecedent (diagramme : DossierAntecedent).
CREATE TABLE dossier_antecedents (
    id_dossier_antecedent BIGINT NOT NULL AUTO_INCREMENT,
    id_dossier            BIGINT NOT NULL,
    id_antecedent         BIGINT NOT NULL,
    niveau_risque         VARCHAR(50),
    commentaire_patient   TEXT,
    date_ajout            DATE NOT NULL DEFAULT (CURRENT_DATE),
    CONSTRAINT pk_dossier_antecedents PRIMARY KEY (id_dossier_antecedent),
    CONSTRAINT uk_dossier_antecedents_pair UNIQUE (id_dossier, id_antecedent),
    CONSTRAINT fk_dossier_antecedents_dossier
        FOREIGN KEY (id_dossier)
        REFERENCES dossiers_medicaux (id_dossier)
        ON DELETE CASCADE,
    CONSTRAINT fk_dossier_antecedents_antecedent
        FOREIGN KEY (id_antecedent)
        REFERENCES antecedents (id_antecedent)
        ON DELETE CASCADE
);

-- Documents archivés dans un dossier médical (DossierMedical 1 -- * Document).
CREATE TABLE documents (
    id_document    BIGINT NOT NULL AUTO_INCREMENT,
    id_dossier     BIGINT NOT NULL,
    titre          VARCHAR(200) NOT NULL,
    type_document  VARCHAR(80) NOT NULL,
    chemin_fichier VARCHAR(500) NOT NULL,
    date_ajout     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_documents PRIMARY KEY (id_document),
    CONSTRAINT fk_documents_dossier
        FOREIGN KEY (id_dossier)
        REFERENCES dossiers_medicaux (id_dossier)
        ON DELETE CASCADE
);

CREATE INDEX idx_antecedents_priorite ON antecedents (priorite, actif);
CREATE INDEX idx_antecedents_type ON antecedents (type, actif);
CREATE INDEX idx_patient_antecedents_antecedent ON patient_antecedents (id_antecedent);
CREATE INDEX idx_dossier_antecedents_antecedent ON dossier_antecedents (id_antecedent);
CREATE INDEX idx_documents_dossier ON documents (id_dossier);

-- =============================================================================
-- MODULE 3 : CONSULTATIONS, ACTES & ODONTOGRAMME (Zakaria)
-- =============================================================================

-- Odontogramme (DossierMedical 1 -- 32 Dent, numérotation FDI adulte 11-18, 21-28, 31-38, 41-48).
CREATE TABLE dents (
    id_dent    BIGINT NOT NULL AUTO_INCREMENT,
    id_dossier BIGINT NOT NULL,
    code_fdi   INT NOT NULL,
    nom        VARCHAR(100) NOT NULL,
    etat       ENUM('SAINE', 'CARIE', 'SOIN', 'COURONNE', 'ABSENTE', 'EXTRAITE') NOT NULL DEFAULT 'SAINE',
    remarque   VARCHAR(500),
    CONSTRAINT pk_dents PRIMARY KEY (id_dent),
    CONSTRAINT uk_dents_dossier_fdi UNIQUE (id_dossier, code_fdi),
    CONSTRAINT chk_dents_code_fdi CHECK (
        (code_fdi BETWEEN 11 AND 18)
        OR (code_fdi BETWEEN 21 AND 28)
        OR (code_fdi BETWEEN 31 AND 38)
        OR (code_fdi BETWEEN 41 AND 48)
    ),
    CONSTRAINT fk_dents_dossier
        FOREIGN KEY (id_dossier)
        REFERENCES dossiers_medicaux (id_dossier)
        ON DELETE CASCADE
);

-- Consultations (DossierMedical 1 -- * Consultation, Medecin 1 -- * Consultation, RDV 1 -- 0..1 Consultation).
CREATE TABLE consultations (
    id_consultation      BIGINT NOT NULL AUTO_INCREMENT,
    id_dossier           BIGINT NOT NULL,
    id_medecin           BIGINT NOT NULL,
    id_rdv               BIGINT,
    date_consultation    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    motif                VARCHAR(255),
    observation_clinique TEXT,
    diagnostic           TEXT,
    statut               ENUM('EN_COURS', 'CLOTUREE') NOT NULL DEFAULT 'EN_COURS',
    date_cloture         DATETIME,
    CONSTRAINT pk_consultations PRIMARY KEY (id_consultation),
    CONSTRAINT uk_consultations_rdv UNIQUE (id_rdv),
    CONSTRAINT fk_consultations_dossier
        FOREIGN KEY (id_dossier)
        REFERENCES dossiers_medicaux (id_dossier)
        ON DELETE CASCADE,
    CONSTRAINT fk_consultations_medecin
        FOREIGN KEY (id_medecin)
        REFERENCES medecins (id_utilisateur)
        ON DELETE RESTRICT,
    CONSTRAINT fk_consultations_rdv
        FOREIGN KEY (id_rdv)
        REFERENCES rdvs (id_rdv)
        ON DELETE SET NULL
);

CREATE INDEX idx_consultations_dossier ON consultations (id_dossier);
CREATE INDEX idx_consultations_medecin ON consultations (id_medecin);
CREATE INDEX idx_consultations_date ON consultations (date_consultation);

-- Référentiel des actes dentaires.
CREATE TABLE actes (
    id_acte     BIGINT NOT NULL AUTO_INCREMENT,
    code        VARCHAR(50) NOT NULL,
    libelle     VARCHAR(200) NOT NULL,
    categorie   VARCHAR(100) NOT NULL,
    tarif_base  DECIMAL(12, 2) NOT NULL,
    acte_global BOOLEAN NOT NULL DEFAULT FALSE,
    actif       BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_actes PRIMARY KEY (id_acte),
    CONSTRAINT uk_actes_code UNIQUE (code),
    CONSTRAINT chk_actes_tarif CHECK (tarif_base >= 0)
);

-- Interventions réalisées lors d'une consultation (Consultation 1 -- * Intervention, Acte 1 -- * Intervention).
CREATE TABLE interventions (
    id_intervention BIGINT NOT NULL AUTO_INCREMENT,
    id_consultation BIGINT NOT NULL,
    id_acte         BIGINT NOT NULL,
    numero_dent     INT,
    zone_dentaire   VARCHAR(80),
    quantite        INT NOT NULL DEFAULT 1,
    prix_applique   DECIMAL(12, 2) NOT NULL,
    remise          DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    total_ligne     DECIMAL(12, 2) NOT NULL,
    note            VARCHAR(500),
    CONSTRAINT pk_interventions PRIMARY KEY (id_intervention),
    CONSTRAINT chk_interventions_numero_dent CHECK (
        numero_dent IS NULL
        OR (numero_dent BETWEEN 11 AND 18)
        OR (numero_dent BETWEEN 21 AND 28)
        OR (numero_dent BETWEEN 31 AND 38)
        OR (numero_dent BETWEEN 41 AND 48)
    ),
    CONSTRAINT chk_interventions_quantite CHECK (quantite > 0),
    CONSTRAINT chk_interventions_prix CHECK (prix_applique >= 0),
    CONSTRAINT chk_interventions_remise CHECK (remise >= 0),
    CONSTRAINT chk_interventions_total CHECK (total_ligne >= 0),
    CONSTRAINT fk_interventions_consultation
        FOREIGN KEY (id_consultation)
        REFERENCES consultations (id_consultation)
        ON DELETE CASCADE,
    CONSTRAINT fk_interventions_acte
        FOREIGN KEY (id_acte)
        REFERENCES actes (id_acte)
        ON DELETE RESTRICT
);

CREATE INDEX idx_interventions_consultation ON interventions (id_consultation);
CREATE INDEX idx_interventions_acte ON interventions (id_acte);

-- =============================================================================
-- MODULE 4 : ORDONNANCES, CERTIFICATS & RÉFÉRENTIELS (Hiba)
-- =============================================================================

CREATE TABLE fournisseurs (
    id_fournisseur BIGINT NOT NULL AUTO_INCREMENT,
    nom            VARCHAR(150) NOT NULL,
    telephone      VARCHAR(30),
    email          VARCHAR(190),
    adresse        VARCHAR(255),
    CONSTRAINT pk_fournisseurs PRIMARY KEY (id_fournisseur)
);

CREATE TABLE medicaments (
    id_medicament  BIGINT NOT NULL AUTO_INCREMENT,
    nom_commercial VARCHAR(150) NOT NULL,
    molecule       VARCHAR(150),
    dosage         VARCHAR(80),
    forme          VARCHAR(80),
    actif          BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_medicaments PRIMARY KEY (id_medicament)
);

-- Relation plusieurs-à-plusieurs Fournisseur * -- * Medicament (fournit).
CREATE TABLE fournisseur_medicaments (
    id_fournisseur BIGINT NOT NULL,
    id_medicament  BIGINT NOT NULL,
    CONSTRAINT pk_fournisseur_medicaments PRIMARY KEY (id_fournisseur, id_medicament),
    CONSTRAINT fk_fm_fournisseur
        FOREIGN KEY (id_fournisseur)
        REFERENCES fournisseurs (id_fournisseur)
        ON DELETE CASCADE,
    CONSTRAINT fk_fm_medicament
        FOREIGN KEY (id_medicament)
        REFERENCES medicaments (id_medicament)
        ON DELETE CASCADE
);

-- Ordonnances (Consultation 1 -- * Ordonnance, Medecin 1 -- * Ordonnance).
CREATE TABLE ordonnances (
    id_ordonnance   BIGINT NOT NULL AUTO_INCREMENT,
    id_consultation BIGINT NOT NULL,
    id_medecin      BIGINT NOT NULL,
    reference       VARCHAR(60) NOT NULL,
    date_emission   DATE NOT NULL DEFAULT (CURRENT_DATE),
    validee         BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_ordonnances PRIMARY KEY (id_ordonnance),
    CONSTRAINT uk_ordonnances_reference UNIQUE (reference),
    CONSTRAINT fk_ordonnances_consultation
        FOREIGN KEY (id_consultation)
        REFERENCES consultations (id_consultation)
        ON DELETE CASCADE,
    CONSTRAINT fk_ordonnances_medecin
        FOREIGN KEY (id_medecin)
        REFERENCES medecins (id_utilisateur)
        ON DELETE RESTRICT
);

-- Prescriptions (Ordonnance 1 -- 1..* Prescription, Medicament 1 -- * Prescription).
CREATE TABLE prescriptions (
    id_prescription BIGINT NOT NULL AUTO_INCREMENT,
    id_ordonnance   BIGINT NOT NULL,
    id_medicament   BIGINT NOT NULL,
    posologie       VARCHAR(255) NOT NULL,
    duree_jours     INT NOT NULL,
    instructions    TEXT,
    CONSTRAINT pk_prescriptions PRIMARY KEY (id_prescription),
    CONSTRAINT chk_prescriptions_duree CHECK (duree_jours > 0),
    CONSTRAINT fk_prescriptions_ordonnance
        FOREIGN KEY (id_ordonnance)
        REFERENCES ordonnances (id_ordonnance)
        ON DELETE CASCADE,
    CONSTRAINT fk_prescriptions_medicament
        FOREIGN KEY (id_medicament)
        REFERENCES medicaments (id_medicament)
        ON DELETE RESTRICT
);

-- Certificats médicaux (Consultation 1 -- * Certificat, Medecin 1 -- * Certificat).
CREATE TABLE certificats (
    id_certificat   BIGINT NOT NULL AUTO_INCREMENT,
    id_consultation BIGINT NOT NULL,
    id_medecin      BIGINT NOT NULL,
    reference       VARCHAR(60) NOT NULL,
    type_certificat VARCHAR(100) NOT NULL,
    date_debut      DATE NOT NULL,
    date_fin        DATE NOT NULL,
    nombre_jours    INT NOT NULL,
    motif           VARCHAR(255),
    valide          BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_certificats PRIMARY KEY (id_certificat),
    CONSTRAINT uk_certificats_reference UNIQUE (reference),
    CONSTRAINT chk_certificats_dates CHECK (date_fin >= date_debut),
    CONSTRAINT chk_certificats_jours CHECK (nombre_jours > 0),
    CONSTRAINT fk_certificats_consultation
        FOREIGN KEY (id_consultation)
        REFERENCES consultations (id_consultation)
        ON DELETE CASCADE,
    CONSTRAINT fk_certificats_medecin
        FOREIGN KEY (id_medecin)
        REFERENCES medecins (id_utilisateur)
        ON DELETE RESTRICT
);

CREATE INDEX idx_ordonnances_consultation ON ordonnances (id_consultation);
CREATE INDEX idx_prescriptions_ordonnance ON prescriptions (id_ordonnance);
CREATE INDEX idx_prescriptions_medicament ON prescriptions (id_medicament);
CREATE INDEX idx_certificats_consultation ON certificats (id_consultation);

-- =============================================================================
-- MODULE 5 : FACTURATION, PAIEMENTS, CABINET & PILOTAGE (Anas)
-- =============================================================================

-- Charges du cabinet (Cabinet 1 -- * Charge).
CREATE TABLE charges (
    id_charge   BIGINT NOT NULL AUTO_INCREMENT,
    id_cabinet  BIGINT NOT NULL,
    libelle     VARCHAR(200) NOT NULL,
    categorie   VARCHAR(100) NOT NULL,
    montant     DECIMAL(12, 2) NOT NULL,
    date_charge DATE NOT NULL,
    CONSTRAINT pk_charges PRIMARY KEY (id_charge),
    CONSTRAINT chk_charges_montant CHECK (montant >= 0),
    CONSTRAINT fk_charges_cabinet
        FOREIGN KEY (id_cabinet)
        REFERENCES cabinets (id_cabinet)
        ON DELETE CASCADE
);

CREATE INDEX idx_charges_cabinet_date ON charges (id_cabinet, date_charge);

-- Factures (Consultation 1 -- 0..1 Facture).
CREATE TABLE factures (
    id_facture      BIGINT NOT NULL AUTO_INCREMENT,
    id_consultation BIGINT NOT NULL,
    numero_facture  VARCHAR(60) NOT NULL,
    date_emission   DATE NOT NULL DEFAULT (CURRENT_DATE),
    montant_brut    DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    part_mutuelle   DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    montant_net     DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    reste_a_payer   DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    statut          ENUM(
        'BROUILLON',
        'VALIDEE',
        'PARTIELLEMENT_PAYEE',
        'PAYEE',
        'ANNULEE'
    ) NOT NULL DEFAULT 'BROUILLON',
    CONSTRAINT pk_factures PRIMARY KEY (id_facture),
    CONSTRAINT uk_factures_numero UNIQUE (numero_facture),
    CONSTRAINT uk_factures_consultation UNIQUE (id_consultation),
    CONSTRAINT chk_factures_montants CHECK (
        montant_brut >= 0 AND part_mutuelle >= 0 AND montant_net >= 0 AND reste_a_payer >= 0
    ),
    CONSTRAINT fk_factures_consultation
        FOREIGN KEY (id_consultation)
        REFERENCES consultations (id_consultation)
        ON DELETE RESTRICT
);

CREATE INDEX idx_factures_statut ON factures (statut);
CREATE INDEX idx_factures_date ON factures (date_emission);

-- Paiements (Facture 1 -- * Paiement).
CREATE TABLE paiements (
    id_paiement      BIGINT NOT NULL AUTO_INCREMENT,
    id_facture       BIGINT NOT NULL,
    reference_unique VARCHAR(80) NOT NULL,
    date_paiement    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    montant          DECIMAL(12, 2) NOT NULL,
    mode_paiement    ENUM('ESPECES', 'CARTE_BANCAIRE', 'CHEQUE', 'VIREMENT') NOT NULL,
    CONSTRAINT pk_paiements PRIMARY KEY (id_paiement),
    CONSTRAINT uk_paiements_reference UNIQUE (reference_unique),
    CONSTRAINT chk_paiements_montant CHECK (montant > 0),
    CONSTRAINT fk_paiements_facture
        FOREIGN KEY (id_facture)
        REFERENCES factures (id_facture)
        ON DELETE CASCADE
);

CREATE INDEX idx_paiements_facture ON paiements (id_facture);
CREATE INDEX idx_paiements_date ON paiements (date_paiement);

-- =============================================================================
-- DONNÉES INITIALES DE DÉMONSTRATION
-- =============================================================================

-- Cabinet unique V1.
INSERT INTO cabinets (id_cabinet, nom, adresse, telephone, email, ice, cabinet_unique_v1)
VALUES (1, 'Cabinet Dentaire DentalSoft', '12 Boulevard Mohammed V, Casablanca',
        '0522000000', 'contact@dentalsoft.ma', '001234567000089', TRUE);

-- Mutuelles de démonstration.
INSERT INTO mutuelles (id_mutuelle, nom, code, taux_couverture)
VALUES
    (1, 'CNSS', 'CNSS', 70.00),
    (2, 'CNOPS', 'CNOPS', 80.00),
    (3, 'RAMED', 'RAMED', 90.00),
    (4, 'Assurance privée', 'PRIVEE', 85.00);

-- Patients de démonstration.
INSERT INTO patients (
    id_patient, code_patient, nom, prenom, age, date_naissance, sexe, cin,
    telephone, email, adresse, profession, groupe_sanguin,
    mutuelle, id_mutuelle, numero_assurance,
    contact_urgence_nom, contact_urgence_telephone
)
VALUES
    (1, 'PAT-0001', 'Alami', 'Sara', 20, '2006-04-12', 'Femme', 'PA001001',
     '0611000001', 'sara.alami@example.ma', '12 rue Al Massira, Casablanca',
     'Étudiante', 'A_POSITIF', 'CNSS', 1, 'ASS-PAT-001',
     'Khadija Alami', '0621000001'),

    (2, 'PAT-0002', 'Badri', 'Youssef', 22, '2004-02-18', 'Homme', 'PA001002',
     '0611000002', 'youssef.badri@example.ma', '8 avenue Mohammed V, Rabat',
     'Technicien informatique', 'O_POSITIF', 'CNSS', 1, 'ASS-PAT-002',
     'Ahmed Badri', '0621000002'),

    (4, 'PAT-0004', 'Kamil', 'Mehdi', 23, '2003-07-09', 'Homme', 'PA001004',
     '0611000004', 'mehdi.kamil@example.ma', '24 quartier Agdal, Rabat',
     'Ingénieur', 'B_POSITIF', 'CNOPS', 2, 'ASS-PAT-004',
     'Nadia Kamil', '0621000004'),

    (5, 'PAT-0005', 'Rokh', 'Zakaria', 18, '2008-01-27', 'Homme', 'PA001005',
     '0611000005', 'zakaria.rokh@example.ma', '5 boulevard Zerktouni, Casablanca',
     'Étudiant', 'AB_POSITIF', 'RAMED', 3, 'ASS-PAT-005',
     'Samira Rokh', '0621000005'),

    (6, 'PAT-0006', 'Hasani', 'Ilyas', 17, '2009-03-14', 'Homme', 'PA001006',
     '0611000006', 'ilyas.hasani@example.ma', '17 rue Ibn Sina, Mohammedia',
     'Lycéen', 'O_NEGATIF', 'CNSS', 1, 'ASS-PAT-006',
     'Mustapha Hasani', '0621000006'),

    (7, 'PAT-0007', 'El Yadini', 'Salma', 20, '2006-08-22', 'Femme', 'PA001007',
     '0611000007', 'salma.yadini@example.ma', '31 quartier Maarif, Casablanca',
     'Étudiante', 'A_NEGATIF', 'CNOPS', 2, 'ASS-PAT-007',
     'Leïla Amine', '0621000007'),

    (8, 'PAT-0008', 'El Ghali', 'Tanae', 30, '1996-05-05', 'Femme', 'PA001008',
     '0611000008', 'elghali.tanae@example.ma', '10 avenue Hassan II, Marrakech',
     'Comptable', 'B_NEGATIF', 'CNSS', 1, 'ASS-PAT-008',
     'Aymane El Fassi', '0621000008'),

    (9, 'PAT-0009', 'Ayman', 'Hamza', 26, '2000-09-11', 'Homme', 'PA001009',
     '0611000009', 'hamza.ayman@example.ma', '6 quartier Al Qods, Tanger',
     'Commercial', 'AB_NEGATIF', 'Assurance privée', 4, 'ASS-PAT-009',
     'Meryem Ayman', '0621000009'),

    (10, 'PAT-0010', 'El Midaoui', 'Btihal', 27, '1999-06-19', 'Femme', 'PA001010',
     '0611000010', 'midaoui.btihal@example.ma', '45 rue des FAR, Fès',
     'Enseignante', 'INCONNU', 'CNOPS', 2, 'ASS-PAT-010',
     'Aziz El Ghali', '0621000010'),

    (11, 'PAT-0011', 'Bennani', 'Nora', 34, '1992-02-04', 'Femme', 'PA001011',
     '0611000011', 'nora.bennani@example.ma', 'Hay Riad, Rabat', 'Architecte',
     'O_POSITIF', 'CNSS', 1, 'ASS-PAT-011', 'Karim Bennani', '0621000011'),

    (12, 'PAT-0012', 'Chraibi', 'Adil', 41, '1985-10-16', 'Homme', 'PA001012',
     '0611000012', 'adil.chraibi@example.ma', 'Palmier, Casablanca', 'Pharmacien',
     'A_POSITIF', 'CNOPS', 2, 'ASS-PAT-012', 'Salma Chraibi', '0621000012'),

    (13, 'PAT-0013', 'Fassi', 'Meryem', 29, '1997-01-23', 'Femme', 'PA001013',
     '0611000013', 'meryem.fassi@example.ma', 'Centre-ville, Meknès', 'Avocate',
     'B_POSITIF', 'Assurance privée', 4, 'ASS-PAT-013', 'Othmane Fassi', '0621000013'),

    (14, 'PAT-0014', 'Idrissi', 'Anas', 52, '1974-11-08', 'Homme', 'PA001014',
     '0611000014', 'anas.idrissi@example.ma', 'Souissi, Rabat', 'Professeur',
     'AB_POSITIF', 'CNOPS', 2, 'ASS-PAT-014', 'Lamia Idrissi', '0621000014'),

    (15, 'PAT-0015', 'Lahlou', 'Imane', 38, '1988-07-30', 'Femme', 'PA001015',
     '0611000015', 'imane.lahlou@example.ma', 'Gueliz, Marrakech', 'Médecin généraliste',
     'O_NEGATIF', 'CNSS', 1, 'ASS-PAT-015', 'Yassine Lahlou', '0621000015'),

    (16, 'PAT-0016', 'Mansouri', 'Rachid', 46, '1980-03-12', 'Homme', 'PA001016',
     '0611000016', 'rachid.mansouri@example.ma', 'Malabata, Tanger', 'Entrepreneur',
     'A_NEGATIF', 'Assurance privée', 4, 'ASS-PAT-016', 'Souad Mansouri', '0621000016'),

    (17, 'PAT-0017', 'Naciri', 'Aya', 24, '2002-05-21', 'Femme', 'PA001017',
     '0611000017', 'aya.naciri@example.ma', 'Narjiss, Fès', 'Designer',
     'B_NEGATIF', 'CNSS', 1, 'ASS-PAT-017', 'Hassan Naciri', '0621000017'),

    (18, 'PAT-0018', 'Ouazzani', 'Omar', 61, '1965-09-14', 'Homme', 'PA001018',
     '0611000018', 'omar.ouazzani@example.ma', 'Californie, Casablanca', 'Retraité',
     'AB_NEGATIF', 'CNOPS', 2, 'ASS-PAT-018', 'Sara Ouazzani', '0621000018'),

    (19, 'PAT-0019', 'Tazi', 'Hiba', 31, '1995-12-03', 'Femme', 'PA001019',
     '0611000019', 'hiba.tazi@example.ma', 'Agdal, Rabat', 'Journaliste',
     'O_POSITIF', 'CNSS', 1, 'ASS-PAT-019', 'Mehdi Tazi', '0621000019'),

    (20, 'PAT-0020', 'Zerouali', 'Samir', 36, '1990-06-25', 'Homme', 'PA001020',
     '0611000020', 'samir.zerouali@example.ma', 'Bourgogne, Casablanca', 'Consultant',
     'A_POSITIF', 'Assurance privée', 4, 'ASS-PAT-020', 'Nadia Zerouali', '0621000020');

-- Rôles initiaux.
INSERT INTO roles (id_role, code, libelle, type)
VALUES
    (1, 'ROLE_ADMIN', 'Administrateur', 'ADMIN'),
    (2, 'ROLE_MEDECIN', 'Médecin dentiste', 'MEDECIN'),
    (3, 'ROLE_SECRETAIRE', 'Secrétaire', 'SECRETAIRE');

-- Privilèges initiaux.
INSERT INTO privileges (id_privilege, code, libelle)
VALUES
    (1, 'AUTH_SESSION_MANAGE', 'Se connecter et se déconnecter'),
    (2, 'PROFILE_SELF_MANAGE', 'Consulter et modifier son propre profil et son mot de passe'),
    (9, 'PATIENT_CREATE', 'Créer une fiche patient'),
    (10, 'PATIENT_READ', 'Rechercher et consulter les informations administratives des patients'),
    (11, 'PATIENT_UPDATE', 'Modifier les informations administratives des patients'),
    (14, 'MEDICAL_RECORD_CREATE', 'Créer un dossier médical'),
    (15, 'MEDICAL_RECORD_READ', 'Consulter un dossier médical'),
    (16, 'MEDICAL_ANTECEDENT_MANAGE', 'Gérer les antécédents médicaux');

-- Attribution des privilèges aux rôles.
INSERT INTO role_privileges (id_role, id_privilege)
VALUES
    (1, 1), (1, 2), (1, 9), (1, 10), (1, 11), (1, 14), (1, 15), (1, 16),
    (2, 1), (2, 2), (2, 9), (2, 10), (2, 11), (2, 14), (2, 15), (2, 16),
    (3, 1), (3, 2), (3, 9), (3, 10), (3, 11), (3, 14), (3, 15), (3, 16);

-- Comptes de démonstration (BCrypt coût 10).
-- admin.omar / Admin@2025 | dr.amine / Medecin@2025 | amina.secretariat / Secretariat@2025
INSERT INTO utilisateurs (
    id_utilisateur, id_cabinet, nom, prenom, email, adresse, cin, tel, sexe,
    login, mot_de_passe, actif, last_login_date, date_naissance, avatar
)
VALUES
    (1, 1, 'Omar', 'Admin', 'admin.omar@dentalpro.ma', 'Casablanca',
     'ADMIN001', '0600000001', 'Homme', 'admin.omar',
     '$2a$10$0/hyu1W9iF68gLrkwd4//uzF7J8xOgbklfjNLnY7ajG41vbA.Q01y',
     TRUE, NULL, '1990-05-10', NULL),
    (2, 1, 'Amine', 'Dentiste', 'dr.amine@dentalpro.ma', 'Casablanca',
     'MED001', '0600000002', 'Homme', 'dr.amine',
     '$2a$10$GAKoXkOb.13cAw8NrlwTauahMDR4AmTOBzFS6VT.mMMghaygFMEPC',
     TRUE, NULL, '1988-03-20', NULL),
    (3, 1, 'Amina', 'Secrétaire', 'amina@dentalpro.ma', 'Casablanca',
     'SEC001', '0600000003', 'Femme', 'amina.secretariat',
     '$2a$10$VXtRZHMzE1Rrjt2SOOZb/OsYUTncHgJwpswqjebr/0mL2ss476ieS',
     TRUE, NULL, '1995-09-15', NULL);

INSERT INTO utilisateur_roles (id_utilisateur, id_role)
VALUES (1, 1), (2, 2), (3, 3);

INSERT INTO staff (
    id_utilisateur, salaire, prime, date_recrutement, solde_conge,
    matricule, fonction, actif
) VALUES
    (2, 18000.00, 2500.00, '2022-01-10', 24, 'MED-0001', 'Médecin dentiste', TRUE),
    (3, 7500.00, 800.00, '2023-06-01', 18, 'SEC-0001', 'Secrétaire médicale', TRUE);

INSERT INTO medecins (id_utilisateur, specialite, numero_ordre, grade)
VALUES (2, 'Chirurgie dentaire et odontologie conservatrice', 'ODM-CASA-45821',
        'Médecin dentiste principal');

INSERT INTO secretaires (id_utilisateur, poste, niveau_etude, langues)
VALUES (3, 'Secrétaire médicale', 'Bac+2 - Secrétariat médical',
        'Arabe, Français, Anglais');

INSERT INTO administrateurs (
    id_utilisateur, niveau_acces, perimetre_administration, date_nomination
) VALUES (1, 'SUPER_ADMIN', 'Configuration, sécurité et gestion globale des utilisateurs',
          '2026-01-01');

-- Dossiers initiaux des patients de démonstration, créés par le dentiste.
INSERT INTO dossiers_medicaux (
    numero_dossier, id_patient, id_medecin_createur
)
SELECT CONCAT('DM-', LPAD(id_patient, 8, '0')), id_patient, 2
FROM patients;

-- Référentiel initial des antécédents.
INSERT INTO antecedents (id_antecedent, code, type, libelle, description, priorite)
VALUES
    (1, 'ALLERGIE_ANESTHESIQUE', 'ALLERGIE',
     'Allergie aux anesthésiques locaux',
     'Risque de réaction grave pendant une anesthésie dentaire.', 'CRITIQUE'),
    (2, 'ALLERGIE_PENICILLINE', 'ALLERGIE',
     'Allergie à la pénicilline ou aux antibiotiques',
     'À vérifier avant toute prescription antibiotique.', 'CRITIQUE'),
    (3, 'CONTRE_INDICATION_ASPIRINE', 'CONTRE_INDICATION',
     'Contre-indication ou allergie à l’aspirine',
     'À vérifier avant prescription et en cas de risque hémorragique.', 'CRITIQUE'),
    (4, 'ALLERGIE_LATEX', 'ALLERGIE',
     'Allergie au latex ou aux matériaux dentaires', NULL, 'ELEVEE'),
    (5, 'ANTICOAGULANT', 'TRAITEMENT_EN_COURS',
     'Traitement anticoagulant ou antiagrégant',
     'Influence le risque hémorragique pendant et après les soins.', 'CRITIQUE'),
    (6, 'BISPHOSPHONATES', 'TRAITEMENT_EN_COURS',
     'Traitement par bisphosphonates ou anti-résorptifs',
     'Risque d’ostéonécrose lors de certains actes invasifs.', 'CRITIQUE'),
    (7, 'TROUBLE_COAGULATION', 'MALADIE_CHRONIQUE',
     'Trouble de coagulation ou risque hémorragique', NULL, 'CRITIQUE'),
    (8, 'CARDIOPATHIE', 'MALADIE_CHRONIQUE',
     'Maladie cardiovasculaire, valve ou pacemaker', NULL, 'ELEVEE'),
    (9, 'DIABETE', 'MALADIE_CHRONIQUE', 'Diabète',
     'Peut modifier la cicatrisation et le risque infectieux.', 'ELEVEE'),
    (10, 'GROSSESSE', 'CONTRE_INDICATION', 'Grossesse ou allaitement',
     'À prendre en compte pour la radiologie et les prescriptions.', 'ELEVEE'),
    (11, 'MALADIE_INFECTIEUSE', 'MALADIE_CHRONIQUE',
     'Hépatite, VIH ou autre maladie infectieuse', NULL, 'ELEVEE'),
    (12, 'ASTHME', 'MALADIE_CHRONIQUE', 'Asthme ou maladie respiratoire', NULL, 'MOYENNE'),
    (13, 'EPILEPSIE', 'MALADIE_CHRONIQUE', 'Épilepsie ou trouble neurologique', NULL, 'ELEVEE'),
    (14, 'MALADIE_RENALE_HEPATIQUE', 'MALADIE_CHRONIQUE',
     'Maladie rénale ou hépatique', 'Peut modifier le choix et le dosage des médicaments.', 'ELEVEE'),
    (15, 'REACTION_SOIN_DENTAIRE', 'CONTRE_INDICATION',
     'Réaction antérieure à une anesthésie ou à un soin dentaire', NULL, 'ELEVEE'),
    (16, 'MALADIE_HEREDITAIRE', 'MALADIE_HEREDITAIRE',
     'Maladie héréditaire importante', NULL, 'MOYENNE'),
    (17, 'CHIRURGIE_IMPORTANTE', 'CHIRURGIE_ANTERIEURE',
     'Intervention chirurgicale ou hospitalisation importante', NULL, 'MOYENNE'),
    (18, 'TABAC_ALCOOL', 'HABITUDE_A_RISQUE',
     'Tabac, alcool ou autre habitude à risque', NULL, 'MOYENNE'),
    (19, 'AUTRE_ANTECEDENT', 'AUTRE', 'Autre information médicale importante', NULL, 'FAIBLE');

UPDATE antecedents SET categorie = type WHERE categorie IS NULL;

-- Référentiel initial des actes dentaires.
INSERT INTO actes (id_acte, code, libelle, categorie, tarif_base, acte_global, actif)
VALUES
    (1, 'CONS-01', 'Consultation dentaire', 'Diagnostic', 250.00, TRUE, TRUE),
    (2, 'DET-01', 'Détartrage complet', 'Prophylaxie', 400.00, TRUE, TRUE),
    (3, 'SOIN-01', 'Traitement de carie (composite)', 'Soins conservateurs', 450.00, FALSE, TRUE),
    (4, 'EXT-01', 'Extraction dentaire simple', 'Chirurgie', 500.00, FALSE, TRUE),
    (5, 'COUR-01', 'Pose de couronne céramo-métallique', 'Prothèse', 2500.00, FALSE, TRUE);

-- Fournisseurs & médicaments de démonstration.
INSERT INTO fournisseurs (id_fournisseur, nom, telephone, email, adresse)
VALUES
    (1, 'PharmaDental Maroc', '0522112233', 'commandes@pharmadental.ma', 'Zone Industrielle, Casablanca'),
    (2, 'MedSupply Distribution', '0537445566', 'contact@medsupply.ma', 'Agdal, Rabat');

INSERT INTO medicaments (id_medicament, nom_commercial, molecule, dosage, forme, actif)
VALUES
    (1, 'Augmentin', 'Amoxicilline / Acide clavulanique', '1g', 'Comprimé', TRUE),
    (2, 'Doliprane', 'Paracétamol', '1000mg', 'Comprimé', TRUE),
    (3, 'Ibuprofène Biogaran', 'Ibuprofène', '400mg', 'Comprimé', TRUE),
    (4, 'EludrilPro', 'Chlorhexidine', '0.1%', 'Bain de bouche', TRUE);

INSERT INTO fournisseur_medicaments (id_fournisseur, id_medicament)
VALUES (1, 1), (1, 2), (1, 4), (2, 2), (2, 3), (2, 4);
>>>>>>> origin/hind-br

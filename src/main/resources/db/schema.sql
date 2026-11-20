-- Création de la base de données utilisée par l'application DentalPro.
CREATE SCHEMA IF NOT EXISTS dentalSoftBD
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE dentalSoftBD;

USE dentalpro;



-- Supprime l'ancienne table avant de la recréer avec des données propres.
DROP TABLE IF EXISTS patients;
--
-- Structure SQL correspondant à la classe Patient :
--   idPatient (Long) -> id_patient BIGINT
--   nom       (String) -> nom VARCHAR
--   age       (Integer) -> age INT
--
CREATE TABLE IF NOT EXISTS patients (
                                        id_patient BIGINT NOT NULL AUTO_INCREMENT,
                                        nom        VARCHAR(100) NOT NULL,
                                        age        INT NOT NULL,
                                        CONSTRAINT pk_patients PRIMARY KEY (id_patient),
                                        CONSTRAINT chk_patients_age CHECK (age >= 0)
);

-- Données initiales définies dans VirtualDataBase.patients().
INSERT INTO patients (id_patient, nom, age)
VALUES
    (1,  'Fadoua',  20),
    (2,  'Omar',    22),
    (4,  'Souhail', 23),
    (5,  'Amine',   18),
    (6,  'Tarek',   17),
    (7,  'Amina',   20),
    (8,  'Tanae',   30),
    (9,  'Ayman',   26),
    (10, 'Btihal',  27);

CREATE TABLE IF NOT EXISTS cabinet (
                                       id_cabinet BIGINT NOT NULL AUTO_INCREMENT,
                                       nom VARCHAR(100) NOT NULL,
                                       adresse VARCHAR(255) NOT NULL,
                                       CONSTRAINT pk_cabinet PRIMARY KEY (id_cabinet)
);

CREATE TABLE IF NOT EXISTS utilisateur (
                                           id_utilisateur BIGINT NOT NULL AUTO_INCREMENT,
                                           nom VARCHAR(100) NOT NULL,
                                           email VARCHAR(150) NOT NULL UNIQUE,
                                           mot_de_passe VARCHAR(255) NOT NULL,
                                           role ENUM('ADMIN', 'MEDECIN', 'SECRETAIRE') NOT NULL,
                                           id_cabinet BIGINT,
                                           CONSTRAINT pk_utilisateur PRIMARY KEY (id_utilisateur),
                                           CONSTRAINT fk_user_cabinet FOREIGN KEY (id_cabinet) REFERENCES cabinet(id_cabinet) ON DELETE SET NULL
);

-- Création de la table rdv avec les bonnes références
CREATE TABLE rdv (
                     id_rdv     BIGINT NOT NULL AUTO_INCREMENT,
                     date_heure DATETIME NOT NULL,
                     statut     VARCHAR(50) NOT NULL DEFAULT 'CONFIRME',
                     id_patient BIGINT NOT NULL,
                     id_medecin BIGINT NOT NULL,
                     CONSTRAINT pk_rdv PRIMARY KEY (id_rdv),
                     CONSTRAINT fk_rdv_patient FOREIGN KEY (id_patient) REFERENCES patients(id_patient) ON DELETE CASCADE,
                     CONSTRAINT fk_rdv_medecin FOREIGN KEY (id_medecin) REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE
);

CREATE TABLE rappel (
                        id_rappel   BIGINT NOT NULL AUTO_INCREMENT,
                        date_envoi  DATETIME NOT NULL,
                        type_rappel VARCHAR(50) NOT NULL,
                        id_rdv      BIGINT NOT NULL,
                        CONSTRAINT pk_rappel PRIMARY KEY (id_rappel),
                        CONSTRAINT fk_rappel_rdv FOREIGN KEY (id_rdv) REFERENCES rdv(id_rdv) ON DELETE CASCADE
);
-- 1. Table des mutuelles (Module Étudiant 1)
CREATE TABLE IF NOT EXISTS mutuelle (
                                        id_mutuelle BIGINT NOT NULL AUTO_INCREMENT,
                                        nom_mutuelle VARCHAR(100) NOT NULL,
                                        taux_couverture DECIMAL(5,2) NOT NULL,
                                        CONSTRAINT pk_mutuelle PRIMARY KEY (id_mutuelle)
);

-- 2. Table du dossier médical (Module Étudiant 1)
CREATE TABLE IF NOT EXISTS dossier_medical (
                                               id_dossier BIGINT NOT NULL AUTO_INCREMENT,
                                               id_patient BIGINT NOT NULL,
                                               remarques_generales TEXT,
                                               CONSTRAINT pk_dossier PRIMARY KEY (id_dossier)
);

-- 3. Table des antécédents médicaux
CREATE TABLE IF NOT EXISTS antecedent (
                                          id_antecedent BIGINT NOT NULL AUTO_INCREMENT,
                                          id_dossier BIGINT NOT NULL,
                                          description TEXT NOT NULL,
                                          CONSTRAINT pk_antecedent PRIMARY KEY (id_antecedent),
                                          CONSTRAINT fk_antecedent_dossier FOREIGN KEY (id_dossier) REFERENCES dossier_medical(id_dossier) ON DELETE CASCADE
);

-- 4. Table des documents et radios
CREATE TABLE IF NOT EXISTS document_medical (
                                                id_doc BIGINT NOT NULL AUTO_INCREMENT,
                                                id_dossier BIGINT NOT NULL,
                                                nom_fichier VARCHAR(255) NOT NULL,
                                                chemin_fichier VARCHAR(500) NOT NULL,
                                                CONSTRAINT pk_doc PRIMARY KEY (id_doc),
                                                CONSTRAINT fk_doc_dossier FOREIGN KEY (id_dossier) REFERENCES dossier_medical(id_dossier) ON DELETE CASCADE
);

-- 5. Catalogue des actes (Module Étudiant 3)
CREATE TABLE IF NOT EXISTS acte (
                                    id_acte BIGINT NOT NULL AUTO_INCREMENT,
                                    nom_acte VARCHAR(100) NOT NULL,
                                    categorie VARCHAR(100),
                                    prix_base DECIMAL(10,2) NOT NULL,
                                    CONSTRAINT pk_acte PRIMARY KEY (id_acte)
);

-- 6. Table des consultations
CREATE TABLE IF NOT EXISTS consultation (
                                            id_consultation BIGINT NOT NULL AUTO_INCREMENT,
                                            id_rdv BIGINT NOT NULL,
                                            notes TEXT,
                                            diagnostic TEXT,
                                            CONSTRAINT pk_consultation PRIMARY KEY (id_consultation)
);

-- 7. Actes réalisés lors d'une consultation
CREATE TABLE IF NOT EXISTS acte_realise (
                                            id_acte_realise BIGINT NOT NULL AUTO_INCREMENT,
                                            id_consultation BIGINT NOT NULL,
                                            id_acte BIGINT NOT NULL,
                                            prix_patient DECIMAL(10,2) NOT NULL,
                                            remise DECIMAL(5,2) DEFAULT 0.00,
                                            CONSTRAINT pk_acte_realise PRIMARY KEY (id_acte_realise),
                                            CONSTRAINT fk_ar_consultation FOREIGN KEY (id_consultation) REFERENCES consultation(id_consultation) ON DELETE CASCADE,
                                            CONSTRAINT fk_ar_acte FOREIGN KEY (id_acte) REFERENCES acte(id_acte) ON DELETE CASCADE
);

-- 8. Odontogramme (État des dents)
CREATE TABLE IF NOT EXISTS dent (
                                    id_dent BIGINT NOT NULL AUTO_INCREMENT,
                                    id_patient BIGINT NOT NULL,
                                    numero_dent INT NOT NULL,
                                    etat VARCHAR(100),
                                    remarque TEXT,
                                    CONSTRAINT pk_dent PRIMARY KEY (id_dent)
);

-- 9. Fournisseurs et Médicaments (Module Étudiant 4)
CREATE TABLE IF NOT EXISTS fournisseur (
                                           id_fournisseur BIGINT NOT NULL AUTO_INCREMENT,
                                           nom VARCHAR(100) NOT NULL,
                                           telephone VARCHAR(20),
                                           CONSTRAINT pk_fournisseur PRIMARY KEY (id_fournisseur)
);

CREATE TABLE IF NOT EXISTS medicament (
                                          id_medicament BIGINT NOT NULL AUTO_INCREMENT,
                                          nom_medicament VARCHAR(100) NOT NULL,
                                          id_fournisseur BIGINT,
                                          CONSTRAINT pk_medicament PRIMARY KEY (id_medicament),
                                          CONSTRAINT fk_med_fournisseur FOREIGN KEY (id_fournisseur) REFERENCES fournisseur(id_fournisseur) ON DELETE SET NULL
);

-- 10. Ordonnances et Prescriptions
CREATE TABLE IF NOT EXISTS ordonnance (
                                          id_ordonnance BIGINT NOT NULL AUTO_INCREMENT,
                                          id_consultation BIGINT NOT NULL,
                                          date_prescription DATE NOT NULL,
                                          CONSTRAINT pk_ordonnance PRIMARY KEY (id_ordonnance),
                                          CONSTRAINT fk_ord_consultation FOREIGN KEY (id_consultation) REFERENCES consultation(id_consultation) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS prescription (
                                            id_prescription BIGINT NOT NULL AUTO_INCREMENT,
                                            id_ordonnance BIGINT NOT NULL,
                                            id_medicament BIGINT NOT NULL,
                                            posologie VARCHAR(255) NOT NULL,
                                            CONSTRAINT pk_prescription PRIMARY KEY (id_prescription),
                                            CONSTRAINT fk_presc_ord FOREIGN KEY (id_ordonnance) REFERENCES ordonnance(id_ordonnance) ON DELETE CASCADE,
                                            CONSTRAINT fk_presc_med FOREIGN KEY (id_medicament) REFERENCES medicament(id_medicament) ON DELETE CASCADE
);

-- 11. Certificats médicaux
CREATE TABLE IF NOT EXISTS certificat (
                                          id_certificat BIGINT NOT NULL AUTO_INCREMENT,
                                          id_consultation BIGINT NOT NULL,
                                          type_certificat VARCHAR(100) NOT NULL,
                                          nombre_jours INT NOT NULL,
                                          date_emission DATE NOT NULL,
                                          CONSTRAINT pk_certificat PRIMARY KEY (id_certificat),
                                          CONSTRAINT fk_cert_consultation FOREIGN KEY (id_consultation) REFERENCES consultation(id_consultation) ON DELETE CASCADE
);

-- 12. Facturation et Paiements (Module Étudiant 5)
CREATE TABLE IF NOT EXISTS facture (
                                       id_facture BIGINT NOT NULL AUTO_INCREMENT,
                                       id_consultation BIGINT NOT NULL,
                                       montant_total DECIMAL(10,2) NOT NULL,
                                       montant_mutuelle DECIMAL(10,2) DEFAULT 0.00,
                                       reste_a_payer DECIMAL(10,2) NOT NULL,
                                       statut VARCHAR(50) NOT NULL DEFAULT 'IMPAYEE',
                                       CONSTRAINT pk_facture PRIMARY KEY (id_facture),
                                       CONSTRAINT fk_facture_consultation FOREIGN KEY (id_consultation) REFERENCES consultation(id_consultation) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS paiement (
                                        id_paiement BIGINT NOT NULL AUTO_INCREMENT,
                                        id_facture BIGINT NOT NULL,
                                        montant_paye DECIMAL(10,2) NOT NULL,
                                        mode_paiement VARCHAR(50) NOT NULL,
                                        date_paiement DATETIME NOT NULL,
                                        CONSTRAINT pk_paiement PRIMARY KEY (id_paiement),
                                        CONSTRAINT fk_paiement_facture FOREIGN KEY (id_facture) REFERENCES facture(id_facture) ON DELETE CASCADE
);



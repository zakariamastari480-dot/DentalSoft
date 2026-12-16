# DentalPro (DentalSoft-G2) — Gestion d'un cabinet dentaire

Application Java Swing / JDBC / MySQL (projet de groupe, 5 étudiants).

## Prérequis
- JDK 25 et Maven 3.9+
- MySQL 8.4 (base `dentalProAuthDB`)

## Installation
1. Crée la base : exécute `src/main/resources/db/schema.sql` dans MySQL.
   Attention : ce script supprime et recrée toutes les tables.
   Sur une base existante, exécute plutôt `src/main/resources/db/migration_historique_patient.sql`.
2. Vérifie `src/main/resources/application.properties` (`dataSource.url`, `dataSource.user`, `dataSource.pass`).
3. Lance l'application :
   ```
   mvn clean package
   java -jar target/DentalPro-Auth-1.0-SNAPSHOT.jar
   ```
4. Tests : `mvn test`

## Comptes de démonstration
| Rôle | Login |
|------|-------|
| Administrateur | `admin.omar` |
| Médecin | `dr.amine` |
| Secrétaire | `amina.secretariat` |

(Les mots de passe sont dans la documentation interne du groupe.)

## Module Patients et dossier médical
- CRUD patients, recherche (nom, téléphone, identifiant), filtres, pagination à ordre déterministe.
- Archivage / désarchivage à la place de la suppression (BF-10) : un patient archivé reste
  consultable mais ne peut plus recevoir de rendez-vous (RG-04, `PatientService.verifierPeutPrendreRendezVous`).
- Dossier médical unique, créé dans la même transaction que la fiche patient (BF-11, RG-01).
- Antécédents avec niveau de risque et commentaire propres à chaque dossier (BF-13).
- Documents et radios : pdf, png, jpg, jpeg, bmp, gif, tif, tiff, dcm, doc, docx, 20 Mo maximum.
- Historique administratif du patient (médecin et secrétaire).
- Droits : la secrétaire ne voit jamais le niveau de risque ni le commentaire des antécédents
  et ne peut pas les modifier (contrôle dans `AccessControl` et les services).

## Architecture
`ui` (vues Swing + contrôleurs) → `service` (règles métier, transactions) → `repository` (JDBC) → MySQL.
Les composants sont câblés par `config/ApplicationContext` à partir de `application.properties`.

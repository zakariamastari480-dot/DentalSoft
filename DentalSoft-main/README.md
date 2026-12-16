# Documents/radios + Historique administratif — intégration

Le dossier `DentalSoft-main/` de ce zip a **la même arborescence que ton projet**
(celui qui contient `pom.xml`). Copie-le par-dessus le tien et accepte le remplacement.

## 1. Fichiers NOUVEAUX (19 → ajoute-les)
Tous sous `src/main/java/ma/dentalPro/` sauf mention :
- `domain/enums/TypeDocument.java`, `TypeActionPatient.java`
- `domain/patient/Document.java`, `HistoriquePatient.java`
- `dto/patient/request/DocumentAddRequest.java`
- `dto/patient/response/DocumentDto.java`, `HistoriquePatientDto.java`
- `repository/api/patient/DocumentRepo.java`, `HistoriquePatientRepo.java`
- `repository/mySql/patient/DocumentRepoImpl.java`, `HistoriquePatientRepoImpl.java`
- `service/patient/api/DocumentService.java`, `HistoriquePatientService.java`
- `service/patient/impl/DocumentServiceImpl.java`, `HistoriquePatientServiceImpl.java`
- `shared/storage/DocumentStorage.java`
- `ui/modules/patient/view/DocumentsPanel.java`, `HistoriquePanel.java`
- `src/main/resources/db/migration_historique_patient.sql`

## 2. Fichiers MODIFIÉS (remplace-les ; le détail exact est dans `changes.patch`)
- `config/ApplicationContext.java` : câblage des nouveaux composants ; l'authentification est créée en premier.
- `service/patient/impl/PatientServiceImpl.java` : journalise modification / archivage / désarchivage.
- `service/patient/impl/PatientRegistrationServiceImpl.java` : journalise la création.
- `ui/modules/patient/controller/api/PatientController.java` et `.../impl/PatientControllerImpl.java` : 5 nouvelles méthodes.
- `ui/modules/patient/view/MedicalRecordPanel.java` : accepte des onglets supplémentaires.
- `ui/modules/patient/view/PatientWorkspaceFrame.java` : ajoute les onglets Documents et Historique.
- `src/main/resources/application.properties` : 4 nouvelles clés (+ `storage.documents.dir` facultative).
- `src/main/resources/db/schema.sql` : table `historique_patient`.

Si tu as modifié ces fichiers de ton côté, applique plutôt le patch : `git apply changes.patch`
(ou reporte les blocs à la main depuis `changes.patch`).

## 3. Base de données
Exécute **une seule fois** `db/migration_historique_patient.sql` dans MySQL (il crée uniquement
`historique_patient`). **Ne relance pas `schema.sql`** : il supprime toutes les tables.
La table `documents` existe déjà.

## 4. Configuration
Si l'application lit un `application.properties` placé à côté du JAR, ajoute-y aussi les 4 clés :
`dao.documentDao`, `dao.historiqueDao`, `service.document`, `service.historique`.
Les fichiers sont stockés dans `<dossier utilisateur>/DentalPro/documents` ; pour changer :
`storage.documents.dir = C:/DentalPro/documents`.

## 5. Règles implémentées
- Formats acceptés : pdf, png, jpg, jpeg, bmp, gif, tif, tiff, dcm, doc, docx ; 20 Mo maximum.
- Fichier copié sous un nom régénéré (UUID) : pas de chemin hors du dossier de stockage.
- Si l'insertion en base échoue, le fichier copié est supprimé ; la suppression du fichier a lieu après le commit.
- Patient archivé : documents consultables, mais ajout/suppression refusés (UI + service).
- Historique : écrit dans la même transaction que l'action, au nom de l'utilisateur connecté ;
  lecture réservée au MEDECIN et à la SECRETAIRE (contrôle dans le service) ; aucune donnée clinique dans les descriptions.
- Onglets du dossier médical : « Documents et radios » (juste après Antécédents), « Historique » (dernier).

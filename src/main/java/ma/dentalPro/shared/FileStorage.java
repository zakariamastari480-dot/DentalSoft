package ma.dentalPro.shared;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/** Stockage des fichiers (photos, radios, documents) dans le dossier « uploads » du projet. */
public final class FileStorage {

    private static final Path RACINE = Paths.get("uploads");

    private FileStorage() {}

    /** Copie le fichier dans uploads/sousDossier/ et retourne le chemin à enregistrer en base. */
    public static String store(File source, String sousDossier) {
        if (source == null || !source.isFile()) {
            throw new ValidationException("Fichier introuvable : " + (source == null ? "null" : source.getPath()));
        }
        try {
            var dossier = RACINE.resolve(sousDossier);
            Files.createDirectories(dossier);
            var nomSur = source.getName().replaceAll("[^a-zA-Z0-9._-]", "_");
            var cible = dossier.resolve(System.currentTimeMillis() + "_" + nomSur);
            Files.copy(source.toPath(), cible, StandardCopyOption.REPLACE_EXISTING);
            return cible.toString();
        } catch (IOException e) {
            throw new RepositoryException("Impossible d'enregistrer le fichier " + source.getName(), e);
        }
    }

    /** Supprime un fichier stocké ; ne bloque jamais l'utilisateur si le fichier a déjà disparu. */
    public static void delete(String chemin) {
        if (chemin == null || chemin.isBlank()) return;
        try {
            Files.deleteIfExists(Paths.get(chemin));
        } catch (IOException e) {
            System.err.println("Impossible de supprimer le fichier " + chemin + " : " + e.getMessage());
        }
    }
}

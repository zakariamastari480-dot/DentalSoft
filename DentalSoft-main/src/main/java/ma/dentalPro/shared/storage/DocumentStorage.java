package ma.dentalPro.shared.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Stockage des fichiers (documents, radios) sur le disque.
 *
 * <p>La base ne contient que le chemin relatif {@code dossier-<id>/<uuid>_<nom>} :
 * le dossier racine peut donc être déplacé sans toucher aux données. Les noms de
 * fichiers sont régénérés (UUID + nom nettoyé), ce qui empêche toute écriture hors
 * du dossier racine.</p>
 */
public class DocumentStorage {

    private final Path root;

    public DocumentStorage(Path root) {
        if (root == null) throw new IllegalArgumentException("Le dossier de stockage est obligatoire");
        this.root = root.toAbsolutePath().normalize();
    }

    public Path root() {
        return root;
    }

    /** Copie le fichier source dans le dossier du dossier médical et retourne son chemin relatif. */
    public String store(long idDossier, Path source) throws IOException {
        var relative = "dossier-" + idDossier + "/" + UUID.randomUUID() + "_"
                + sanitize(source.getFileName().toString());
        var target = resolve(relative);
        Files.createDirectories(target.getParent());
        Files.copy(source, target);
        return relative;
    }

    /** Retourne le chemin absolu d'un fichier stocké ; refuse tout chemin hors de la racine. */
    public Path resolve(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new IllegalArgumentException("Chemin de document vide");
        }
        var target = root.resolve(relativePath).normalize();
        if (!target.startsWith(root)) {
            throw new IllegalArgumentException("Chemin de document invalide");
        }
        return target;
    }

    public boolean exists(String relativePath) {
        try {
            return Files.isRegularFile(resolve(relativePath));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    /** Supprime le fichier sans lever d'exception (retourne false s'il reste sur le disque). */
    public boolean deleteQuietly(String relativePath) {
        try {
            Files.deleteIfExists(resolve(relativePath));
            return true;
        } catch (IOException | IllegalArgumentException exception) {
            System.err.println("[Stockage] Suppression impossible : " + exception.getMessage());
            return false;
        }
    }

    /** Nom lisible du fichier (sans le préfixe UUID) à partir du chemin relatif. */
    public static String displayName(String relativePath) {
        if (relativePath == null) return "";
        var name = relativePath.substring(relativePath.lastIndexOf('/') + 1);
        var separator = name.indexOf('_');
        return separator >= 0 ? name.substring(separator + 1) : name;
    }

    /** Extension en minuscules, sans le point ("" si absente). */
    public static String extension(String fileName) {
        if (fileName == null) return "";
        var dot = fileName.lastIndexOf('.');
        return dot < 0 || dot == fileName.length() - 1
                ? "" : fileName.substring(dot + 1).toLowerCase();
    }

    private static String sanitize(String fileName) {
        var extension = extension(fileName);
        var base = extension.isEmpty() ? fileName : fileName.substring(0, fileName.length() - extension.length() - 1);
        base = base.replaceAll("[^A-Za-z0-9_-]", "-").replaceAll("-{2,}", "-");
        if (base.length() > 80) base = base.substring(0, 80);
        if (base.isBlank()) base = "fichier";
        return extension.isEmpty() ? base : base + "." + extension.replaceAll("[^a-z0-9]", "");
    }
}

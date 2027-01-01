package ma.dentalPro.shared;

/**
 * Signale une donnée invalide saisie par l'utilisateur (champ obligatoire absent, format incorrect...).
 * Le message est destiné à être affiché tel quel à l'utilisateur.
 */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}

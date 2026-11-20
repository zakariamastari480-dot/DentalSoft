package ma.dentalPro.shared;

import java.util.regex.Pattern;

/** Validations réutilisables : champs obligatoires, email, téléphone. */
public final class Validator {

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    // Format marocain : 05/06/07 + 8 chiffres, ou +212 suivi de 5/6/7 + 8 chiffres
    private static final Pattern TELEPHONE = Pattern.compile("^(\\+212|0)[5-7][0-9]{8}$");

    private Validator() {}

    public static boolean isBlank(String valeur) {
        return valeur == null || valeur.isBlank();
    }

    public static boolean isEmail(String valeur) {
        return valeur != null && EMAIL.matcher(valeur.trim()).matches();
    }

    public static boolean isTelephone(String valeur) {
        return valeur != null && TELEPHONE.matcher(valeur.trim().replace(" ", "")).matches();
    }

    public static void required(String valeur, String champ) {
        if (isBlank(valeur)) {
            throw new ValidationException("Le champ « " + champ + " » est obligatoire.");
        }
    }
}

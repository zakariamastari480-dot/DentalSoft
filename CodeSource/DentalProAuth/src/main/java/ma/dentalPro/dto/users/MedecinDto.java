package ma.dentalPro.dto.users;

public record MedecinDto(
        Long id,
        String nom,
        String prenom,
        String specialite,
        String numeroOrdre,
        String grade
) {
}
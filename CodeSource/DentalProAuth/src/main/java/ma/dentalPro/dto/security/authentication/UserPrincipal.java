package ma.dentalPro.dto.security.authentication;

<<<<<<< HEAD
=======

>>>>>>> 5a750d599c03c6af8a1d381523c14a17a381fd8e
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.enums.Sexe;

// Représentation “sécurisée” de l’utilisateur authentifié côté service et UI (pas de mot de passe).
<<<<<<< HEAD
public record UserPrincipal(
        Long id,
        String nom,
        String email,
        String login,
        RoleType role,
        Sexe sexe,
        List<String> privileges,
        LocalDateTime previousLoginAt,
        LocalDateTime sessionStartedAt
) {
 public LocalDateTime sessionStartedAt() {
  return sessionStartedAt;
 }
}
=======
 public record UserPrincipal(
         Long id,
         String nom,
         String email,
         String login,
         RoleType role,
         Sexe sexe,
         List<String> privileges,
         LocalDateTime previousLoginAt,
         LocalDateTime sessionStartedAt
 ) {
 }
>>>>>>> 5a750d599c03c6af8a1d381523c14a17a381fd8e

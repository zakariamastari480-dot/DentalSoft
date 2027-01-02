package ma.dentalPro.repository.api.security;


import ma.dentalPro.domain.users.Utilisateur;
import ma.dentalPro.repository.api.CrudRepo;

public interface UserRepo extends CrudRepo<Utilisateur, Long>
{
        Utilisateur findByLogin(String login);

        boolean isActive(Long id);

        void setActive(Long id, boolean actif);

        /** Crée les lignes propres au rôle si elles manquent ; ne supprime jamais rien. */
        void ensureRoleProfile(Long id, ma.dentalPro.domain.enums.RoleType type,
                               String specialite, String numeroOrdre, String poste, String matricule);

        /**
         * @deprecated utiliser findByLogin puis PasswordEncoder.matches dans le service.
         */
        @Deprecated
        Utilisateur findByLoginAndPassword(String login, String encodedPassword);

}

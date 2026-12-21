# DentalPro — Modules Authentification et Patient

## Présentation

DentalPro est une application de bureau Java destinée à la gestion des patients d’un cabinet dentaire. Le présent projet pédagogique se concentre sur deux modules :

- l’authentification, la session et le profil de l’utilisateur connecté ;
- la gestion administrative et médicale des patients.

L’application utilise Swing pour l’interface graphique, JDBC pour l’accès à MySQL et un contexte d’application léger pour assembler les composants. Les cas d’utilisation décrits dans la présentation fonctionnelle sont traduits en contrats de services, puis en contrôleurs, dépôts et écrans.

## Périmètre fonctionnel

### Module Authentification

Le module permet à un utilisateur de :

- se connecter avec un identifiant et un mot de passe ;
- consulter les informations de sa session ;
- se déconnecter ;
- consulter et modifier son propre profil ;
- changer son mot de passe.

L’authentification suit le scénario suivant :

1. `LoginFormValidator` contrôle les champs du formulaire.
2. `UserRepo` recherche le compte à partir du login normalisé.
3. `PasswordEncoder` compare le mot de passe saisi au hash BCrypt enregistré.
4. `RoleRepo` charge le rôle et les privilèges associés.
5. `AuthService` crée un `UserPrincipal` sans exposer le mot de passe.
6. La date de dernière connexion est mise à jour.

Les erreurs de validation sont retournées par champ. Un login inconnu ou un mot de passe incorrect produit volontairement le même message afin de ne pas révéler l’existence d’un compte.

#### Contrats de service

`AuthService` expose les cas d’utilisation principaux :

```java
AuthResult authenticate(AuthRequest request);
void logout();
UserPrincipal getCurrentPrincipal();
UserProfileDto getCurrentProfile();
UserProfileDto updateCurrentProfile(UserProfileUpdateRequest request);
void changePassword(PasswordChangeRequest request);
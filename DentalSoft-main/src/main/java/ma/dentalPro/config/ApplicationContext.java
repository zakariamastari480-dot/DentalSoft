package ma.dentalPro.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import ma.dentalPro.repository.api.patient.AntecedentRepo;
import ma.dentalPro.repository.api.patient.DocumentRepo;
import ma.dentalPro.repository.api.patient.HistoriquePatientRepo;
import ma.dentalPro.repository.api.patient.DossierMedicalRepo;
import ma.dentalPro.repository.api.patient.MutuelleRepo;
import ma.dentalPro.repository.api.patient.PatientRepo;
import ma.dentalPro.repository.api.security.RoleRepo;
import ma.dentalPro.repository.api.security.UserRepo;
import ma.dentalPro.service.patient.api.*;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.authentication.api.LoginFormValidator;
import ma.dentalPro.service.security.authentication.api.PasswordEncoder;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import ma.dentalPro.shared.storage.DocumentStorage;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.service.shared.security.AccessControl;
// Factory - Singleton
public class ApplicationContext {

    private static final String CONFIG_PROPERTY = "dentalpro.config";
    private static final String CONFIG_FILE = "application.properties";

    private final static ApplicationContext INSTANCE = new ApplicationContext() ;

    Map<Class<?>, Object> beansByClass = new HashMap<>();
    private Connection connection;
    private String initializationError;

    private ApplicationContext() {

        try {
            Properties props = new Properties();
            try (var configFile = openExternalConfiguration()) {
                props.load(configFile);
            }

            var patientRepoClassName = requiredProperty(props, "dao.patientDao");
            var antecedentRepoClassName = requiredProperty(props, "dao.antecedentDao");
            var dossierMedicalRepoClassName = requiredProperty(props, "dao.dossierMedicalDao");
            var mutuelleRepoClassName = requiredProperty(props, "dao.mutuelleDao");
            var documentRepoClassName = requiredProperty(props, "dao.documentDao");
            var historiqueRepoClassName = requiredProperty(props, "dao.historiqueDao");
            var documentServiceClassName = requiredProperty(props, "service.document");
            var historiqueServiceClassName = requiredProperty(props, "service.historique");
            var patientServiceClassName = requiredProperty(props, "service.patient");
            var antecedentServiceClassName = requiredProperty(props, "service.antecedent");
            var dossierMedicalServiceClassName = requiredProperty(props, "service.dossierMedical");
            var mutuelleServiceClassName = requiredProperty(props, "service.mutuelle");
            var registrationServiceClassName = requiredProperty(props, "service.patientRegistration");
            var patientFormValidatorClassName = requiredProperty(props, "service.patientFormValidator");
            var patientControllerClassName = requiredProperty(props, "controller.patientController");
            var userRepoClassName = requiredProperty(props, "dao.userDao");
            var roleRepoClassName = requiredProperty(props, "dao.roleDao");
            var validatorClassName = requiredProperty(props, "service.loginFormValidator");
            var passwordEncoderClassName = requiredProperty(props, "service.passwordEncoder");
            var authServiceClassName = requiredProperty(props, "service.authService");
            var loginControllerClassName = requiredProperty(props, "controller.loginController");

            var cPatientRepo = Class.forName(patientRepoClassName);
            var cAntecedentRepo = Class.forName(antecedentRepoClassName);
            var cDossierMedicalRepo = Class.forName(dossierMedicalRepoClassName);
            var cMutuelleRepo = Class.forName(mutuelleRepoClassName);
            var cDocumentRepo = Class.forName(documentRepoClassName);
            var cHistoriqueRepo = Class.forName(historiqueRepoClassName);
            var cDocumentService = Class.forName(documentServiceClassName);
            var cHistoriqueService = Class.forName(historiqueServiceClassName);
            var cPatientService = Class.forName(patientServiceClassName);
            var cAntecedentService = Class.forName(antecedentServiceClassName);
            var cDossierMedicalService = Class.forName(dossierMedicalServiceClassName);
            var cMutuelleService = Class.forName(mutuelleServiceClassName);
            var cRegistrationService = Class.forName(registrationServiceClassName);
            var cPatientFormValidator = Class.forName(patientFormValidatorClassName);
            var cPatientCtr = Class.forName(patientControllerClassName);
            var cUserRepo = Class.forName(userRepoClassName);
            var cRoleRepo = Class.forName(roleRepoClassName);
            var cValidator = Class.forName(validatorClassName);
            var cPasswordEncoder = Class.forName(passwordEncoderClassName);
            var cAuthService = Class.forName(authServiceClassName);
            var cLoginController = Class.forName(loginControllerClassName);

            connection = JdbcConnectionFactory.createConnection(props);

            // L'authentification est créée en premier : l'historique du patient a besoin
            // de l'utilisateur connecté.
            UserRepo userRepo = (UserRepo)cUserRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            RoleRepo roleRepo = (RoleRepo)cRoleRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            LoginFormValidator validator = (LoginFormValidator)cValidator
                    .getDeclaredConstructor()
                    .newInstance();
            PasswordEncoder passwordEncoder = (PasswordEncoder)cPasswordEncoder
                    .getDeclaredConstructor()
                    .newInstance();
            AuthService authService = (AuthService)cAuthService
                    .getDeclaredConstructor(
                            UserRepo.class,
                            RoleRepo.class,
                            LoginFormValidator.class,
                            PasswordEncoder.class)
                    .newInstance(userRepo, roleRepo, validator, passwordEncoder);
            AccessControl accessControl = new AccessControl(authService);
            PatientRepo repo = (PatientRepo)cPatientRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            AntecedentRepo antecedentRepo = (AntecedentRepo)cAntecedentRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            DossierMedicalRepo dossierMedicalRepo =
                    (DossierMedicalRepo)cDossierMedicalRepo
                            .getDeclaredConstructor(Connection.class)
                            .newInstance(connection);
            MutuelleRepo mutuelleRepo = (MutuelleRepo)cMutuelleRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            PatientFormValidator patientFormValidator =
                    (PatientFormValidator)cPatientFormValidator
                            .getDeclaredConstructor()
                            .newInstance();
            var transactionManager = new JdbcTransactionManager(connection);
            HistoriquePatientRepo historiqueRepo = (HistoriquePatientRepo)cHistoriqueRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            HistoriquePatientService historiqueService =
                    (HistoriquePatientService)cHistoriqueService
                            .getDeclaredConstructor(
                                    HistoriquePatientRepo.class,
                                    AuthService.class)
                            .newInstance(historiqueRepo, authService);
            DocumentRepo documentRepo = (DocumentRepo)cDocumentRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            var documentStorage = new DocumentStorage(documentStorageDirectory(props));
            DocumentService documentService = (DocumentService)cDocumentService
                    .getDeclaredConstructor(
                            DocumentRepo.class,
                            DossierMedicalRepo.class,
                            PatientRepo.class,
                            DocumentStorage.class,
                            HistoriquePatientService.class,
                            JdbcTransactionManager.class, AccessControl.class)
                    .newInstance(
                            documentRepo, dossierMedicalRepo, repo, documentStorage,
                            historiqueService, transactionManager, accessControl);
            AntecedentService antecedentService = (AntecedentService)cAntecedentService
                    .getDeclaredConstructor(AntecedentRepo.class, AccessControl.class,
                            HistoriquePatientService.class, JdbcTransactionManager.class)
                    .newInstance(antecedentRepo, accessControl,
                            historiqueService, transactionManager);
            MutuelleService mutuelleService = (MutuelleService)cMutuelleService
                    .getDeclaredConstructor(
                            MutuelleRepo.class,
                            JdbcTransactionManager.class, AccessControl.class)
                    .newInstance(mutuelleRepo, transactionManager, accessControl);
            DossierMedicalService dossierMedicalService =
                    (DossierMedicalService)cDossierMedicalService
                            .getDeclaredConstructor(DossierMedicalRepo.class, AccessControl.class)
                            .newInstance(dossierMedicalRepo, accessControl);
            PatientService service = (PatientService)cPatientService
                    .getDeclaredConstructor(
                            PatientRepo.class,
                            AntecedentService.class,
                            MutuelleService.class,
                            PatientFormValidator.class,
                            JdbcTransactionManager.class, AccessControl.class,
                            HistoriquePatientService.class)
                    .newInstance(
                            repo, antecedentService, mutuelleService,
                            patientFormValidator, transactionManager, accessControl,
                            historiqueService);
            PatientRegistrationService registrationService =
                    (PatientRegistrationService)cRegistrationService
                            .getDeclaredConstructor(
                                    PatientRepo.class,
                                    AntecedentService.class,
                                    MutuelleService.class,
                                    DossierMedicalService.class,
                                    PatientFormValidator.class,
                                    JdbcTransactionManager.class,
                                    HistoriquePatientService.class, AccessControl.class)
                            .newInstance(
                                    repo, antecedentService, mutuelleService,
                                    dossierMedicalService,
                                    patientFormValidator, transactionManager,
                                    historiqueService, accessControl);
            PatientController controller = (PatientController)cPatientCtr
                    .getDeclaredConstructor(
                            PatientService.class,
                            PatientRegistrationService.class,
                            AntecedentService.class,
                            DossierMedicalService.class,
                            MutuelleService.class,
                            DocumentService.class,
                            HistoriquePatientService.class)
                    .newInstance(
                            service, registrationService,
                            antecedentService, dossierMedicalService,
                            mutuelleService, documentService, historiqueService);
            LoginController loginController = (LoginController)cLoginController
                    .getDeclaredConstructor(
                            AuthService.class,
                            PatientController.class)
                    .newInstance(authService, controller);
            beansByClass.put(Connection.class, connection);
            beansByClass.put(PatientRepo.class, repo);
            beansByClass.put(AntecedentRepo.class, antecedentRepo);
            beansByClass.put(DossierMedicalRepo.class, dossierMedicalRepo);
            beansByClass.put(MutuelleRepo.class, mutuelleRepo);
            beansByClass.put(DocumentRepo.class, documentRepo);
            beansByClass.put(HistoriquePatientRepo.class, historiqueRepo);
            beansByClass.put(DocumentStorage.class, documentStorage);
            beansByClass.put(DocumentService.class, documentService);
            beansByClass.put(HistoriquePatientService.class, historiqueService);
            beansByClass.put(PatientService.class, service);
            beansByClass.put(AntecedentService.class, antecedentService);
            beansByClass.put(DossierMedicalService.class, dossierMedicalService);
            beansByClass.put(MutuelleService.class, mutuelleService);
            beansByClass.put(PatientRegistrationService.class, registrationService);
            beansByClass.put(JdbcTransactionManager.class, transactionManager);
            beansByClass.put(PatientFormValidator.class, patientFormValidator);
            beansByClass.put(PatientController.class, controller);
            beansByClass.put(UserRepo.class, userRepo);
            beansByClass.put(RoleRepo.class, roleRepo);
            beansByClass.put(LoginFormValidator.class, validator);
            beansByClass.put(PasswordEncoder.class, passwordEncoder);
            beansByClass.put(AuthService.class, authService);
            beansByClass.put(LoginController.class, loginController);
            beansByClass.put(AccessControl.class, accessControl);
            beansByClass.put(ma.dentalPro.service.security.users.UserManagementService.class,
                    new ma.dentalPro.service.security.users.UserManagementService(
                            userRepo, roleRepo, passwordEncoder, authService, transactionManager));
            beansByClass.put(ma.dentalPro.service.cabinet.CabinetService.class,
                    new ma.dentalPro.service.cabinet.CabinetService(connection, authService));


            /**
             * On peut demande à la JVM d’exécuter closeConnection() juste avant l’arrêt de l’application :
             * @Runtime.getRuntime() récupère l’environnement d’exécution de la JVM.
             * @addShutdownHook(...) enregistre une tâche à exécuter lors de l’arrêt.
             * @newThread(...) crée cette tâche.
             * @this::closeConnection est une référence vers la méthode closeConnection().
             */
            Runtime.getRuntime().addShutdownHook(new Thread(this::closeConnection));


        }
        catch (IOException e) {
            failInitialization("Lecture de application.properties impossible.\n\n" + e.getMessage(), e);
        }
        catch (ClassNotFoundException e) {
            failInitialization("Une classe déclarée dans application.properties est introuvable :\n"
                    + e.getMessage(), e);
        }
        catch (NoSuchMethodException e) {
            failInitialization("Un composant configuré ne possède pas le constructeur attendu :\n"
                    + e.getMessage(), e);
        }
        catch (InstantiationException e) {
            failInitialization("Impossible de créer un composant de l’application :\n"
                    + e.getMessage(), e);
        }
        catch (IllegalStateException e) {
            failInitialization(e.getMessage(), e);
        }
        catch (Exception e) {
            var cause = rootCause(e);
            var message = cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
            failInitialization(message, cause);
        }

    }

    public static ApplicationContext getInstance() {
        return INSTANCE;
    }

    public <T> T getBean(Class<T> beanClass) {
        var objet =  beansByClass.get(beanClass);
        return beanClass.cast(objet);
    }

    public boolean isReady() {
        return initializationError == null && connection != null
                && beansByClass.containsKey(LoginController.class);
    }

    public String getInitializationError() {
        return initializationError;
    }

    /** Dossier de stockage des documents : propriété facultative, sinon ~/DentalPro/documents. */
    private Path documentStorageDirectory(Properties properties) {
        var configured = properties.getProperty("storage.documents.dir");
        if (configured != null && !configured.isBlank()) return Path.of(configured.trim());
        return Path.of(System.getProperty("user.home"), "DentalPro", "documents");
    }

    private String requiredProperty(Properties properties, String key) {
        var value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Propriété obligatoire absente ou vide dans application.properties : " + key);
        }
        return value.trim();
    }

    private void failInitialization(String message, Throwable error) {
        initializationError = message;
        System.err.println("Échec du démarrage de DentalPro : " + message);
        if (error != null) error.printStackTrace(System.err);
        closeConnection();
        beansByClass.clear();
    }

    private Throwable rootCause(Throwable error) {
        var cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
    }

    /**
     * Recherche une configuration externe. L'option JVM est prioritaire, puis
     * viennent le répertoire courant, le répertoire du JAR et le chemin utilisé
     * pendant le développement dans l'IDE.
     */
    private InputStream openExternalConfiguration() throws IOException {
        var configuredPath = System.getProperty(CONFIG_PROPERTY);
        if (configuredPath != null && !configuredPath.isBlank()) {
            return openRequired(Path.of(configuredPath),
                    "Le fichier indiqué par -D" + CONFIG_PROPERTY + " est introuvable");
        }

        var workingDirectoryFile = Path.of(CONFIG_FILE).toAbsolutePath().normalize();
        if (Files.isRegularFile(workingDirectoryFile)) {
            return Files.newInputStream(workingDirectoryFile);
        }

        try {
            var applicationLocation = Path.of(ApplicationContext.class
                    .getProtectionDomain().getCodeSource().getLocation().toURI());
            var applicationDirectory = Files.isDirectory(applicationLocation)
                    ? applicationLocation
                    : applicationLocation.getParent();
            if (applicationDirectory != null) {
                var jarDirectoryFile = applicationDirectory.resolve(CONFIG_FILE).normalize();
                if (Files.isRegularFile(jarDirectoryFile)) {
                    return Files.newInputStream(jarDirectoryFile);
                }
            }
        } catch (Exception ignored) {
            // La recherche continue avec le chemin de développement.
        }

        var developmentFile = Path.of("src", "main", "resources", CONFIG_FILE)
                .toAbsolutePath().normalize();
        if (Files.isRegularFile(developmentFile)) {
            return Files.newInputStream(developmentFile);
        }

        throw new IOException("Fichier " + CONFIG_FILE + " introuvable. "
                + "Placez-le à côté du JAR ou indiquez son chemin avec -D"
                + CONFIG_PROPERTY + "=/chemin/application.properties");
    }

    private InputStream openRequired(Path path, String message) throws IOException {
        var normalizedPath = path.toAbsolutePath().normalize();
        if (!Files.isRegularFile(normalizedPath)) {
            throw new IOException(message + " : " + normalizedPath);
        }
        return Files.newInputStream(normalizedPath);
    }

    private void closeConnection() {
        if (connection == null) {
            return;
        }
        try {
            if (!connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            System.err.println("Error while closing JDBC connection : " + e.getMessage());
        }
    }

}
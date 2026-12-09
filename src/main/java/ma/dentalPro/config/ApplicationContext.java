package ma.dentalPro.config;

import java.io.IOException;
<<<<<<< HEAD
=======
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
>>>>>>> origin/hind-br
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
<<<<<<< HEAD
import ma.dentalPro.repository.api.AntecedentRepo;
import ma.dentalPro.repository.api.ConsultationLectureRepo;
import ma.dentalPro.repository.api.DocumentRepo;
import ma.dentalPro.repository.api.DossierAntecedentRepo;
import ma.dentalPro.repository.api.DossierMedicalRepo;
import ma.dentalPro.repository.api.HistoriqueAdministratifRepo;
import ma.dentalPro.repository.api.MutuelleRepo;
import ma.dentalPro.repository.api.PatientRepo;
import ma.dentalPro.service.api.DossierMedicalService;
import ma.dentalPro.service.api.MutuelleService;
import ma.dentalPro.service.api.PatientService;
import ma.dentalPro.service.impl.DossierMedicalServiceImpl;
import ma.dentalPro.service.impl.PatientServiceImpl;
import ma.dentalPro.ui.controllers.api.DossierMedicalController;
import ma.dentalPro.ui.controllers.api.MutuelleController;
import ma.dentalPro.ui.controllers.api.PatientController;

public class ApplicationContext {

    private static final ApplicationContext INSTANCE = new ApplicationContext();

    private final Map<Class<?>, Object> beansByClass = new HashMap<>();
    private Connection connection;

    private ApplicationContext() {
        try {
            var cl = Thread.currentThread().getContextClassLoader();
            var configFile = cl.getResourceAsStream("application.properties");

            Properties props = new Properties();
            props.load(configFile);

            connection = JdbcConnectionFactory.createConnection(props);
            beansByClass.put(Connection.class, connection);

            // ---- Module Patient + Historique Administratif ----
            var cPatientRepo = Class.forName(props.getProperty("dao.patientDao"));
            var cPatientService = Class.forName(props.getProperty("service.patientService"));
            var cPatientCtr = Class.forName(props.getProperty("controller.patientController"));

            PatientRepo repo = (PatientRepo) cPatientRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);

            HistoriqueAdministratifRepo histRepo = null;
            String histDaoClass = props.getProperty("dao.historiqueAdminDao");
            if (histDaoClass != null && !histDaoClass.isBlank()) {
                histRepo = (HistoriqueAdministratifRepo) Class.forName(histDaoClass)
                        .getDeclaredConstructor(Connection.class)
                        .newInstance(connection);
                beansByClass.put(HistoriqueAdministratifRepo.class, histRepo);
            }

            PatientService service;
            if (histRepo != null) {
                service = new PatientServiceImpl(repo, histRepo);
            } else {
                service = (PatientService) cPatientService
                        .getDeclaredConstructor(PatientRepo.class)
                        .newInstance(repo);
            }

            PatientController controller = (PatientController) cPatientCtr
                    .getDeclaredConstructor(PatientService.class)
                    .newInstance(service);

            beansByClass.put(PatientRepo.class, repo);
            beansByClass.put(PatientService.class, service);
            beansByClass.put(PatientController.class, controller);

            // ---- Module Mutuelle ----
            var cMutuelleRepo = Class.forName(props.getProperty("dao.mutuelleDao"));
            var cMutuelleService = Class.forName(props.getProperty("service.mutuelleService"));
            var cMutuelleCtr = Class.forName(props.getProperty("controller.mutuelleController"));

            MutuelleRepo mutuelleRepo = (MutuelleRepo) cMutuelleRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            MutuelleService mutuelleService = (MutuelleService) cMutuelleService
                    .getDeclaredConstructor(MutuelleRepo.class)
                    .newInstance(mutuelleRepo);
            MutuelleController mutuelleController = (MutuelleController) cMutuelleCtr
                    .getDeclaredConstructor(MutuelleService.class)
                    .newInstance(mutuelleService);

            beansByClass.put(MutuelleRepo.class, mutuelleRepo);
            beansByClass.put(MutuelleService.class, mutuelleService);
            beansByClass.put(MutuelleController.class, mutuelleController);

            // ---- Module Dossier médical ----
            var cDossierRepo = Class.forName(props.getProperty("dao.dossierMedicalDao"));
            var cAntecedentRepo = Class.forName(props.getProperty("dao.antecedentDao"));
            var cDocumentRepo = Class.forName(props.getProperty("dao.documentDao"));
            var cDossierService = Class.forName(props.getProperty("service.dossierMedicalService"));
            var cDossierCtr = Class.forName(props.getProperty("controller.dossierMedicalController"));

            DossierMedicalRepo dossierRepo = (DossierMedicalRepo) cDossierRepo
                    .getDeclaredConstructor(Connection.class).newInstance(connection);
            AntecedentRepo antecedentRepo = (AntecedentRepo) cAntecedentRepo
                    .getDeclaredConstructor(Connection.class).newInstance(connection);
            DocumentRepo documentRepo = (DocumentRepo) cDocumentRepo
                    .getDeclaredConstructor(Connection.class).newInstance(connection);

            DossierAntecedentRepo daRepo = null;
            String daDaoClass = props.getProperty("dao.dossierAntecedentDao");
            if (daDaoClass != null && !daDaoClass.isBlank()) {
                daRepo = (DossierAntecedentRepo) Class.forName(daDaoClass)
                        .getDeclaredConstructor(Connection.class).newInstance(connection);
                beansByClass.put(DossierAntecedentRepo.class, daRepo);
            }

            ConsultationLectureRepo consultRepo = null;
            String consultDaoClass = props.getProperty("dao.consultationLectureDao");
            if (consultDaoClass != null && !consultDaoClass.isBlank()) {
                consultRepo = (ConsultationLectureRepo) Class.forName(consultDaoClass)
                        .getDeclaredConstructor(Connection.class).newInstance(connection);
                beansByClass.put(ConsultationLectureRepo.class, consultRepo);
            }

            DossierMedicalService dossierService;
            if (daRepo != null || consultRepo != null) {
                dossierService = new DossierMedicalServiceImpl(
                        dossierRepo, antecedentRepo, documentRepo, daRepo, consultRepo);
            } else {
                dossierService = (DossierMedicalService) cDossierService
                        .getDeclaredConstructor(DossierMedicalRepo.class, AntecedentRepo.class, DocumentRepo.class)
                        .newInstance(dossierRepo, antecedentRepo, documentRepo);
            }

            DossierMedicalController dossierController = (DossierMedicalController) cDossierCtr
                    .getDeclaredConstructor(DossierMedicalService.class, PatientService.class)
                    .newInstance(dossierService, service);

            beansByClass.put(DossierMedicalRepo.class, dossierRepo);
            beansByClass.put(AntecedentRepo.class, antecedentRepo);
            beansByClass.put(DocumentRepo.class, documentRepo);
            beansByClass.put(DossierMedicalService.class, dossierService);
            beansByClass.put(DossierMedicalController.class, dossierController);

            Runtime.getRuntime().addShutdownHook(new Thread(this::closeConnection));

        } catch (NullPointerException e) {
            System.err.println("Error while finding application.properties file : " + e.getMessage());
        } catch (IOException e) {
            System.err.println("Error loading data from properties file : " + e.getMessage());
        } catch (ClassNotFoundException e) {
            System.err.println("Error while loading Class (Class Name may be wrong ) : " + e.getMessage());
        } catch (NoSuchMethodException e) {
            System.err.println("Error while calling Constructor  : " + e.getMessage());
        } catch (InstantiationException e) {
            System.err.println("Error while creating instance   : " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Error   : " + e.getMessage());
        }
    }

    public static ApplicationContext getInstance() {
        return INSTANCE;
    }

    public <T> T getBean(Class<T> beanClass) {
        var objet = beansByClass.get(beanClass);
        return beanClass.cast(objet);
=======
import ma.dentalPro.repository.api.patient.AntecedentRepo;
import ma.dentalPro.repository.api.patient.DossierMedicalRepo;
import ma.dentalPro.repository.api.patient.PatientRepo;
import ma.dentalPro.repository.api.security.RoleRepo;
import ma.dentalPro.repository.api.security.UserRepo;
import ma.dentalPro.service.patient.api.*;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.authentication.api.LoginFormValidator;
import ma.dentalPro.service.security.authentication.api.PasswordEncoder;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;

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
            var patientServiceClassName = requiredProperty(props, "service.patient");
            var antecedentServiceClassName = requiredProperty(props, "service.antecedent");
            var dossierMedicalServiceClassName = requiredProperty(props, "service.dossierMedical");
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
            var cPatientService = Class.forName(patientServiceClassName);
            var cAntecedentService = Class.forName(antecedentServiceClassName);
            var cDossierMedicalService = Class.forName(dossierMedicalServiceClassName);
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
            PatientFormValidator patientFormValidator =
                                        (PatientFormValidator)cPatientFormValidator
                                        .getDeclaredConstructor()
                                        .newInstance();
            var transactionManager = new JdbcTransactionManager(connection);
            AntecedentService antecedentService = (AntecedentService)cAntecedentService
                                        .getDeclaredConstructor(AntecedentRepo.class)
                                        .newInstance(antecedentRepo);
            DossierMedicalService dossierMedicalService =
                                        (DossierMedicalService)cDossierMedicalService
                                        .getDeclaredConstructor(DossierMedicalRepo.class)
                                        .newInstance(dossierMedicalRepo);
            PatientService service = (PatientService)cPatientService
                                        .getDeclaredConstructor(
                                                PatientRepo.class,
                                                AntecedentService.class,
                                                PatientFormValidator.class,
                                                JdbcTransactionManager.class)
                                        .newInstance(
                                                repo, antecedentService,
                                                patientFormValidator, transactionManager);
            PatientRegistrationService registrationService =
                                        (PatientRegistrationService)cRegistrationService
                                        .getDeclaredConstructor(
                                                PatientRepo.class,
                                                AntecedentService.class,
                                                DossierMedicalService.class,
                                                PatientFormValidator.class,
                                                JdbcTransactionManager.class)
                                        .newInstance(
                                                repo, antecedentService, dossierMedicalService,
                                                patientFormValidator, transactionManager);
            PatientController controller = (PatientController)cPatientCtr
                                        .getDeclaredConstructor(
                                                PatientService.class,
                                                PatientRegistrationService.class,
                                                AntecedentService.class,
                                                DossierMedicalService.class)
                                        .newInstance(
                                                service, registrationService,
                                                antecedentService, dossierMedicalService);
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
            LoginController loginController = (LoginController)cLoginController
                                        .getDeclaredConstructor(
                                                AuthService.class,
                                                PatientController.class)
                                        .newInstance(authService, controller);
            beansByClass.put(Connection.class, connection);
            beansByClass.put(PatientRepo.class, repo);
            beansByClass.put(AntecedentRepo.class, antecedentRepo);
            beansByClass.put(DossierMedicalRepo.class, dossierMedicalRepo);
            beansByClass.put(PatientService.class, service);
            beansByClass.put(AntecedentService.class, antecedentService);
            beansByClass.put(DossierMedicalService.class, dossierMedicalService);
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
>>>>>>> origin/hind-br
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
<<<<<<< HEAD
}
=======

}
>>>>>>> origin/hind-br

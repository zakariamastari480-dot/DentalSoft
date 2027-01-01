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

import ma.dentalPro.repository.api.AntecedentRepo;
import ma.dentalPro.repository.api.ConsultationLectureRepo;
import ma.dentalPro.repository.api.DocumentRepo;
import ma.dentalPro.repository.api.DossierAntecedentRepo;
import ma.dentalPro.repository.api.DossierMedicalRepo;
import ma.dentalPro.repository.api.HistoriqueAdministratifRepo;
import ma.dentalPro.repository.api.MutuelleRepo;
import ma.dentalPro.repository.api.PatientRepo;
import ma.dentalPro.repository.api.RoleRepo;
import ma.dentalPro.repository.api.UserRepo;
import ma.dentalPro.service.api.AntecedentService;
import ma.dentalPro.service.api.AuthService;
import ma.dentalPro.service.api.DossierMedicalService;
import ma.dentalPro.service.api.LoginFormValidator;
import ma.dentalPro.service.api.MutuelleService;
import ma.dentalPro.service.api.PasswordEncoder;
import ma.dentalPro.service.api.PatientFormValidator;
import ma.dentalPro.service.api.PatientRegistrationService;
import ma.dentalPro.service.api.PatientService;
import ma.dentalPro.service.impl.DossierMedicalServiceImpl;
import ma.dentalPro.service.impl.PatientServiceImpl;
import ma.dentalPro.ui.controllers.api.DossierMedicalController;
import ma.dentalPro.ui.controllers.api.LoginController;
import ma.dentalPro.ui.controllers.api.MutuelleController;
import ma.dentalPro.ui.controllers.api.PatientController;

// Factory - Singleton
public class ApplicationContext {

    private static final String CONFIG_PROPERTY = "dentalpro.config";
    private static final String CONFIG_FILE = "application.properties";

    private static final ApplicationContext INSTANCE = new ApplicationContext();

    private final Map<Class<?>, Object> beansByClass = new HashMap<>();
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
            var transactionManager = new JdbcTransactionManager(connection);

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

            AntecedentRepo antecedentRepo = (AntecedentRepo) cAntecedentRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            DossierMedicalRepo dossierMedicalRepo = (DossierMedicalRepo) cDossierMedicalRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);

            DocumentRepo documentRepo = null;
            String docDaoClass = props.getProperty("dao.documentDao");
            if (docDaoClass != null && !docDaoClass.isBlank()) {
                documentRepo = (DocumentRepo) Class.forName(docDaoClass)
                        .getDeclaredConstructor(Connection.class)
                        .newInstance(connection);
                beansByClass.put(DocumentRepo.class, documentRepo);
            }

            DossierAntecedentRepo daRepo = null;
            String daDaoClass = props.getProperty("dao.dossierAntecedentDao");
            if (daDaoClass != null && !daDaoClass.isBlank()) {
                daRepo = (DossierAntecedentRepo) Class.forName(daDaoClass)
                        .getDeclaredConstructor(Connection.class)
                        .newInstance(connection);
                beansByClass.put(DossierAntecedentRepo.class, daRepo);
            }

            ConsultationLectureRepo consultRepo = null;
            String consultDaoClass = props.getProperty("dao.consultationLectureDao");
            if (consultDaoClass != null && !consultDaoClass.isBlank()) {
                consultRepo = (ConsultationLectureRepo) Class.forName(consultDaoClass)
                        .getDeclaredConstructor(Connection.class)
                        .newInstance(connection);
                beansByClass.put(ConsultationLectureRepo.class, consultRepo);
            }

            PatientFormValidator patientFormValidator = (PatientFormValidator) cPatientFormValidator
                    .getDeclaredConstructor()
                    .newInstance();
            AntecedentService antecedentService = (AntecedentService) cAntecedentService
                    .getDeclaredConstructor(AntecedentRepo.class)
                    .newInstance(antecedentRepo);

            DossierMedicalService dossierMedicalService;
            if (documentRepo != null && (daRepo != null || consultRepo != null)) {
                dossierMedicalService = new DossierMedicalServiceImpl(
                        dossierMedicalRepo, antecedentRepo, documentRepo, daRepo, consultRepo);
            } else {
                dossierMedicalService = (DossierMedicalService) cDossierMedicalService
                        .getDeclaredConstructor(DossierMedicalRepo.class)
                        .newInstance(dossierMedicalRepo);
            }

            PatientService service;
            if (histRepo != null) {
                service = new PatientServiceImpl(repo, histRepo);
            } else {
                service = (PatientService) cPatientService
                        .getDeclaredConstructor(
                                PatientRepo.class,
                                AntecedentService.class,
                                PatientFormValidator.class,
                                JdbcTransactionManager.class)
                        .newInstance(
                                repo, antecedentService,
                                patientFormValidator, transactionManager);
            }

            PatientRegistrationService registrationService = (PatientRegistrationService) cRegistrationService
                    .getDeclaredConstructor(
                            PatientRepo.class,
                            AntecedentService.class,
                            DossierMedicalService.class,
                            PatientFormValidator.class,
                            JdbcTransactionManager.class)
                    .newInstance(
                            repo, antecedentService, dossierMedicalService,
                            patientFormValidator, transactionManager);

            PatientController controller = (PatientController) cPatientCtr
                    .getDeclaredConstructor(
                            PatientService.class,
                            PatientRegistrationService.class,
                            AntecedentService.class,
                            DossierMedicalService.class)
                    .newInstance(
                            service, registrationService,
                            antecedentService, dossierMedicalService);

            // ---- Module Mutuelle (optionnel si configuré dans application.properties) ----
            String mutuelleDaoClass = props.getProperty("dao.mutuelleDao");
            String mutuelleServiceClass = props.getProperty("service.mutuelleService");
            String mutuelleCtrClass = props.getProperty("controller.mutuelleController");
            if (mutuelleDaoClass != null && !mutuelleDaoClass.isBlank()
                    && mutuelleServiceClass != null && !mutuelleServiceClass.isBlank()
                    && mutuelleCtrClass != null && !mutuelleCtrClass.isBlank()) {
                MutuelleRepo mutuelleRepo = (MutuelleRepo) Class.forName(mutuelleDaoClass)
                        .getDeclaredConstructor(Connection.class)
                        .newInstance(connection);
                MutuelleService mutuelleService = (MutuelleService) Class.forName(mutuelleServiceClass)
                        .getDeclaredConstructor(MutuelleRepo.class)
                        .newInstance(mutuelleRepo);
                MutuelleController mutuelleController = (MutuelleController) Class.forName(mutuelleCtrClass)
                        .getDeclaredConstructor(MutuelleService.class)
                        .newInstance(mutuelleService);

                beansByClass.put(MutuelleRepo.class, mutuelleRepo);
                beansByClass.put(MutuelleService.class, mutuelleService);
                beansByClass.put(MutuelleController.class, mutuelleController);
            }

            UserRepo userRepo = (UserRepo) cUserRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            RoleRepo roleRepo = (RoleRepo) cRoleRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            LoginFormValidator validator = (LoginFormValidator) cValidator
                    .getDeclaredConstructor()
                    .newInstance();
            PasswordEncoder passwordEncoder = (PasswordEncoder) cPasswordEncoder
                    .getDeclaredConstructor()
                    .newInstance();
            AuthService authService = (AuthService) cAuthService
                    .getDeclaredConstructor(
                            UserRepo.class,
                            RoleRepo.class,
                            LoginFormValidator.class,
                            PasswordEncoder.class)
                    .newInstance(userRepo, roleRepo, validator, passwordEncoder);
            LoginController loginController = (LoginController) cLoginController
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

            // DossierMedicalController optionnel si configuré
            String dossierCtrClass = props.getProperty("controller.dossierMedicalController");
            if (dossierCtrClass != null && !dossierCtrClass.isBlank()) {
                DossierMedicalController dossierController = (DossierMedicalController) Class.forName(dossierCtrClass)
                        .getDeclaredConstructor(DossierMedicalService.class, PatientService.class)
                        .newInstance(dossierMedicalService, service);
                beansByClass.put(DossierMedicalController.class, dossierController);
            }

            Runtime.getRuntime().addShutdownHook(new Thread(this::closeConnection));

        } catch (IOException e) {
            failInitialization("Lecture de application.properties impossible.\n\n" + e.getMessage(), e);
        } catch (ClassNotFoundException e) {
            failInitialization("Une classe déclarée dans application.properties est introuvable :\n"
                    + e.getMessage(), e);
        } catch (NoSuchMethodException e) {
            failInitialization("Un composant configuré ne possède pas le constructeur attendu :\n"
                    + e.getMessage(), e);
        } catch (InstantiationException e) {
            failInitialization("Impossible de créer un composant de l’application :\n"
                    + e.getMessage(), e);
        } catch (IllegalStateException e) {
            failInitialization(e.getMessage(), e);
        } catch (Exception e) {
            var cause = rootCause(e);
            var message = cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
            failInitialization(message, cause);
        }
    }

    public static ApplicationContext getInstance() {
        return INSTANCE;
    }

    public <T> T getBean(Class<T> beanClass) {
        var objet = beansByClass.get(beanClass);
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
        if (error != null) {
            error.printStackTrace(System.err);
        }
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
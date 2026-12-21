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
import ma.dentalPro.repository.api.cabinet.CabinetDao;
import ma.dentalPro.repository.api.patient.AntecedentRepo;
import ma.dentalPro.repository.api.patient.DossierMedicalRepo;
import ma.dentalPro.repository.api.patient.PatientRepo;
import ma.dentalPro.repository.api.rdv.IndisponibiliteDao;
import ma.dentalPro.repository.api.rdv.RappelDao;
import ma.dentalPro.repository.api.rdv.RdvDao;
import ma.dentalPro.repository.api.security.RoleRepo;
import ma.dentalPro.repository.api.security.UserManagerDao;
import ma.dentalPro.repository.api.security.UserRepo;
import ma.dentalPro.repository.jdbc.rdv.RappelDaoImpl;
import ma.dentalPro.repository.jdbc.security.UserManagerDaoImpl;
import ma.dentalPro.service.api.cabinet.CabinetService;
import ma.dentalPro.service.api.rdv.RappelService;
import ma.dentalPro.service.api.rdv.RdvService;
import ma.dentalPro.service.api.security.UserManagerService;
import ma.dentalPro.service.impl.cabinet.CabinetServiceImpl;
import ma.dentalPro.service.impl.rdv.RappelServiceImpl;
import ma.dentalPro.service.impl.rdv.RdvServiceImpl;
import ma.dentalPro.service.impl.security.UserManagerServiceImpl;
import ma.dentalPro.service.patient.api.AntecedentService;
import ma.dentalPro.service.patient.api.DossierMedicalService;
import ma.dentalPro.service.patient.api.PatientFormValidator;
import ma.dentalPro.service.patient.api.PatientRegistrationService;
import ma.dentalPro.service.patient.api.PatientService;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.authentication.api.LoginFormValidator;
import ma.dentalPro.service.security.authentication.api.PasswordEncoder;
import ma.dentalPro.service.security.authentication.impl.AuthServiceImpl;
import ma.dentalPro.service.security.authorization.api.AccessControlService;
import ma.dentalPro.service.security.authorization.impl.AccessControlServiceImpl;
import ma.dentalPro.service.security.session.api.SessionAccessApi;
import ma.dentalPro.service.security.session.impl.SessionAccessApiImpl;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;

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

            var rdvDaoClassName = optionalProperty(
                    props, "dao.rdvDao", "ma.dentalPro.repository.mySql.rdv.RdvDaoImpl");
            var indispoDaoClassName = optionalProperty(
                    props, "dao.indisponibiliteDao", "ma.dentalPro.repository.mySql.rdv.IndisponibiliteDaoImpl");
            var rdvServiceClassName = optionalProperty(
                    props, "service.rdvService", "ma.dentalPro.service.impl.rdv.RdvServiceImpl");
            var cabinetDaoClassName = optionalProperty(
                    props, "dao.cabinetDao", "ma.dentalPro.repository.mySql.cabinet.CabinetDaoImpl");
            var cabinetServiceClassName = optionalProperty(
                    props, "service.cabinetService", "ma.dentalPro.service.impl.cabinet.CabinetServiceImpl");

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

            PatientRepo repo = (PatientRepo) cPatientRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            AntecedentRepo antecedentRepo = (AntecedentRepo) cAntecedentRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            DossierMedicalRepo dossierMedicalRepo = (DossierMedicalRepo) cDossierMedicalRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            PatientFormValidator patientFormValidator = (PatientFormValidator) cPatientFormValidator
                    .getDeclaredConstructor()
                    .newInstance();
            var transactionManager = new JdbcTransactionManager(connection);
            AntecedentService antecedentService = (AntecedentService) cAntecedentService
                    .getDeclaredConstructor(AntecedentRepo.class)
                    .newInstance(antecedentRepo);
            DossierMedicalService dossierMedicalService = (DossierMedicalService) cDossierMedicalService
                    .getDeclaredConstructor(DossierMedicalRepo.class)
                    .newInstance(dossierMedicalRepo);
            PatientService service = (PatientService) cPatientService
                    .getDeclaredConstructor(
                            PatientRepo.class,
                            AntecedentService.class,
                            PatientFormValidator.class,
                            JdbcTransactionManager.class)
                    .newInstance(
                            repo, antecedentService,
                            patientFormValidator, transactionManager);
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

            AccessControlService accessControlService = new AccessControlServiceImpl();
            SessionAccessApi sessionAccessApi = new SessionAccessApiImpl(authService);
            UserManagerDao userManagerDao = new UserManagerDaoImpl(connection);
            if (authService instanceof AuthServiceImpl authImpl) {
                authImpl.setUserManagerDao(userManagerDao);
            }
            UserManagerService userManagerService = new UserManagerServiceImpl(
                    userManagerDao, passwordEncoder, accessControlService);

            var cRdvDao = Class.forName(rdvDaoClassName);
            RdvDao rdvDao = instantiateWithConnectionOrDefault(cRdvDao, connection);

            var cIndispoDao = Class.forName(indispoDaoClassName);
            IndisponibiliteDao indispoDao = instantiateWithConnectionOrDefault(cIndispoDao, connection);

            RdvService rdvService = new RdvServiceImpl(rdvDao, indispoDao, authService, accessControlService);

            RappelDao rappelDao = new RappelDaoImpl(connection);
            RappelService rappelService = new RappelServiceImpl(rappelDao, rdvDao, accessControlService);

            CabinetDao cabinetDao = null;
            CabinetService cabinetService = null;
            try {
                var cCabinetDao = Class.forName(cabinetDaoClassName);
                cabinetDao = instantiateWithConnectionOrDefault(cCabinetDao, connection);
                cabinetService = new CabinetServiceImpl(cabinetDao, authService, accessControlService);
            } catch (Exception ignored) {
                // Optionnel si CabinetDaoImpl n'est pas encore compilé
            }

            PatientController controller = (PatientController) cPatientCtr
                    .getDeclaredConstructor(
                            PatientService.class,
                            PatientRegistrationService.class,
                            AntecedentService.class,
                            DossierMedicalService.class,
                            RdvService.class)
                    .newInstance(
                            service, registrationService,
                            antecedentService, dossierMedicalService,
                            rdvService);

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
            beansByClass.put(RdvDao.class, rdvDao);
            beansByClass.put(IndisponibiliteDao.class, indispoDao);
            beansByClass.put(RdvService.class, rdvService);
            beansByClass.put(RappelDao.class, rappelDao);
            beansByClass.put(RappelService.class, rappelService);
            if (cabinetDao != null) {
                beansByClass.put(CabinetDao.class, cabinetDao);
            }
            if (cabinetService != null) {
                beansByClass.put(CabinetService.class, cabinetService);
            }
            beansByClass.put(PatientController.class, controller);
            beansByClass.put(UserRepo.class, userRepo);
            beansByClass.put(RoleRepo.class, roleRepo);
            beansByClass.put(UserManagerDao.class, userManagerDao);
            beansByClass.put(UserManagerService.class, userManagerService);
            beansByClass.put(AccessControlService.class, accessControlService);
            beansByClass.put(SessionAccessApi.class, sessionAccessApi);
            beansByClass.put(LoginFormValidator.class, validator);
            beansByClass.put(PasswordEncoder.class, passwordEncoder);
            beansByClass.put(AuthService.class, authService);
            beansByClass.put(LoginController.class, loginController);

            // Ferme proprement la connexion JDBC à l'arrêt de la JVM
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

    @SuppressWarnings("unchecked")
    private <T> T instantiateWithConnectionOrDefault(Class<?> clazz, Connection conn) throws Exception {
        try {
            return (T) clazz.getDeclaredConstructor(Connection.class).newInstance(conn);
        } catch (NoSuchMethodException ex) {
            return (T) clazz.getDeclaredConstructor().newInstance();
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

    private String optionalProperty(Properties properties, String key, String defaultValue) {
        var value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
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
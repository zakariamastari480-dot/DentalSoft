package ma.dentalPro.config;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import ma.dentalPro.repository.CertificatRepository;
import ma.dentalPro.repository.MedicamentRepository;
import ma.dentalPro.repository.OrdonnanceRepository;
import ma.dentalPro.repository.PrescriptionRepository;
import ma.dentalPro.repository.api.patient.AntecedentRepo;
import ma.dentalPro.repository.api.patient.DossierMedicalRepo;
import ma.dentalPro.repository.api.patient.PatientRepo;
import ma.dentalPro.repository.api.security.RoleRepo;
import ma.dentalPro.repository.api.security.UserRepo;
import ma.dentalPro.service.CertificatService;
import ma.dentalPro.service.OrdonnanceService;
import ma.dentalPro.service.impl.CertificatServiceImpl;
import ma.dentalPro.service.impl.MedicamentServiceImpl;
import ma.dentalPro.service.impl.OrdonnanceServiceImpl;
import ma.dentalPro.service.patient.api.AntecedentService;
import ma.dentalPro.service.patient.api.DossierMedicalService;
import ma.dentalPro.service.patient.api.PatientFormValidator;
import ma.dentalPro.service.patient.api.PatientRegistrationService;
import ma.dentalPro.service.patient.api.PatientService;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.authentication.api.LoginFormValidator;
import ma.dentalPro.service.security.authentication.api.PasswordEncoder;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.ui.modules.patient.controller.impl.PatientControllerImpl;

/** Fabrique Singleton des composants de l'application DentalPro. */
public class ApplicationContext {

    private static final String CONFIG_PROPERTY = "dentalpro.config";
    private static final String CONFIG_FILE = "application.properties";

    private static final ApplicationContext INSTANCE = new ApplicationContext();

    private final Map<Class<?>, Object> beansByClass = new HashMap<>();
    private Connection connection;
    private String initializationError;
    private String lastOrdonnanceError;
    private String lastCertificatError;

    private ApplicationContext() {
        try {
            Properties props = new Properties();
            try (InputStream configFile = openExternalConfiguration()) {
                props.load(configFile);
            }

            String patientRepoClassName = requiredProperty(props, "dao.patientDao");
            String antecedentRepoClassName = requiredProperty(props, "dao.antecedentDao");
            String dossierMedicalRepoClassName = requiredProperty(props, "dao.dossierMedicalDao");
            String patientServiceClassName = requiredProperty(props, "service.patient");
            String antecedentServiceClassName = requiredProperty(props, "service.antecedent");
            String dossierMedicalServiceClassName = requiredProperty(props, "service.dossierMedical");
            String registrationServiceClassName = requiredProperty(props, "service.patientRegistration");
            String patientFormValidatorClassName = requiredProperty(props, "service.patientFormValidator");
            String patientControllerClassName = requiredProperty(props, "controller.patientController");
            String userRepoClassName = requiredProperty(props, "dao.userDao");
            String roleRepoClassName = requiredProperty(props, "dao.roleDao");
            String validatorClassName = requiredProperty(props, "service.loginFormValidator");
            String passwordEncoderClassName = requiredProperty(props, "service.passwordEncoder");
            String authServiceClassName = requiredProperty(props, "service.authService");
            String loginControllerClassName = requiredProperty(props, "controller.loginController");

            Class<?> cPatientRepo = Class.forName(patientRepoClassName);
            Class<?> cAntecedentRepo = Class.forName(antecedentRepoClassName);
            Class<?> cDossierMedicalRepo = Class.forName(dossierMedicalRepoClassName);
            Class<?> cPatientService = Class.forName(patientServiceClassName);
            Class<?> cAntecedentService = Class.forName(antecedentServiceClassName);
            Class<?> cDossierMedicalService = Class.forName(dossierMedicalServiceClassName);
            Class<?> cRegistrationService = Class.forName(registrationServiceClassName);
            Class<?> cPatientFormValidator = Class.forName(patientFormValidatorClassName);
            Class<?> cPatientCtr = Class.forName(patientControllerClassName);
            Class<?> cUserRepo = Class.forName(userRepoClassName);
            Class<?> cRoleRepo = Class.forName(roleRepoClassName);
            Class<?> cValidator = Class.forName(validatorClassName);
            Class<?> cPasswordEncoder = Class.forName(passwordEncoderClassName);
            Class<?> cAuthService = Class.forName(authServiceClassName);
            Class<?> cLoginController = Class.forName(loginControllerClassName);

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
            JdbcTransactionManager transactionManager = new JdbcTransactionManager(connection);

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
                    .newInstance(repo, antecedentService, patientFormValidator, transactionManager);
            PatientRegistrationService registrationService = (PatientRegistrationService) cRegistrationService
                    .getDeclaredConstructor(
                            PatientRepo.class,
                            AntecedentService.class,
                            DossierMedicalService.class,
                            PatientFormValidator.class,
                            JdbcTransactionManager.class)
                    .newInstance(repo, antecedentService, dossierMedicalService,
                            patientFormValidator, transactionManager);

            OrdonnanceRepository ordonnanceRepo = createOptionalDao(
                    props, "dao.ordonnanceDao", OrdonnanceRepository.class, connection);
            if (ordonnanceRepo == null) {
                ordonnanceRepo = instantiateByClassName(
                        "ma.dentalPro.repository.impl.OrdonnanceRepositoryJdbcImpl",
                        OrdonnanceRepository.class, connection);
            }

            CertificatRepository certificatRepo = createOptionalDao(
                    props, "dao.certificatDao", CertificatRepository.class, connection);
            if (certificatRepo == null) {
                certificatRepo = instantiateByClassName(
                        "ma.dentalPro.repository.impl.CertificatRepositoryJdbcImpl",
                        CertificatRepository.class, connection);
            }

            MedicamentRepository medicamentRepo = createOptionalDao(
                    props, "dao.medicamentDao", MedicamentRepository.class, connection);
            if (medicamentRepo == null) {
                medicamentRepo = instantiateByClassName(
                        "ma.dentalPro.repository.impl.MedicamentRepositoryJdbcImpl",
                        MedicamentRepository.class, connection);
            }

            PrescriptionRepository prescriptionRepo = createOptionalDao(
                    props, "dao.prescriptionDao", PrescriptionRepository.class, connection);
            if (prescriptionRepo == null) {
                prescriptionRepo = instantiateByClassName(
                        "ma.dentalPro.repository.impl.PrescriptionRepositoryJdbcImpl",
                        PrescriptionRepository.class, connection);
            }

            OrdonnanceServiceImpl ordonnanceService = createOrdonnanceService(
                    props, ordonnanceRepo, prescriptionRepo, medicamentRepo);
            CertificatServiceImpl certificatService = createCertificatService(
                    props, certificatRepo);
            MedicamentServiceImpl medicamentService = createOptionalService(
                    props, "service.medicament", MedicamentServiceImpl.class, medicamentRepo, connection);
            if (medicamentService == null && medicamentRepo != null) {
                medicamentService = new MedicamentServiceImpl(medicamentRepo);
            }

            PatientController controller = createPatientController(
                    cPatientCtr, service, registrationService, antecedentService, dossierMedicalService,
                    ordonnanceService, certificatService, medicamentService);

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
                    .getDeclaredConstructor(AuthService.class, PatientController.class)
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

            if (ordonnanceRepo != null) beansByClass.put(OrdonnanceRepository.class, ordonnanceRepo);
            if (certificatRepo != null) beansByClass.put(CertificatRepository.class, certificatRepo);
            if (medicamentRepo != null) beansByClass.put(MedicamentRepository.class, medicamentRepo);
            if (prescriptionRepo != null) beansByClass.put(PrescriptionRepository.class, prescriptionRepo);

            if (ordonnanceService != null) {
                beansByClass.put(OrdonnanceService.class, ordonnanceService);
                beansByClass.put(OrdonnanceServiceImpl.class, ordonnanceService);
            }
            if (certificatService != null) {
                beansByClass.put(CertificatService.class, certificatService);
                beansByClass.put(CertificatServiceImpl.class, certificatService);
            }
            if (medicamentService != null) {
                beansByClass.put(MedicamentServiceImpl.class, medicamentService);
            }

            beansByClass.put(UserRepo.class, userRepo);
            beansByClass.put(RoleRepo.class, roleRepo);
            beansByClass.put(LoginFormValidator.class, validator);
            beansByClass.put(PasswordEncoder.class, passwordEncoder);
            beansByClass.put(AuthService.class, authService);
            beansByClass.put(LoginController.class, loginController);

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
            Throwable cause = rootCause(e);
            String message = cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
            failInitialization(message, cause);
        }
    }

    private <T> T createOptionalDao(Properties props, String propKey,
                                    Class<T> expectedType, Connection conn) {
        String className = props.getProperty(propKey);
        if (className == null || className.isBlank()) {
            return null;
        }
        return instantiateByClassName(className.trim(), expectedType, conn);
    }

    private <T> T instantiateByClassName(String className, Class<T> expectedType, Connection conn) {
        try {
            Class<?> clazz = Class.forName(className);
            Constructor<?> ctor = clazz.getDeclaredConstructor(Connection.class);
            ctor.setAccessible(true);
            Object instance = ctor.newInstance(conn);
            return expectedType.cast(instance);
        } catch (Exception e) {
            Throwable cause = rootCause(e);
            System.err.println("Avertissement : DAO optionnel non chargé (" + className + ") : "
                    + cause.getClass().getSimpleName() + " - " + cause.getMessage());
            return null;
        }
    }

    private OrdonnanceServiceImpl createOrdonnanceService(
            Properties props,
            OrdonnanceRepository ordRepo,
            PrescriptionRepository presRepo,
            MedicamentRepository medRepo
    ) {
        if (ordRepo == null || presRepo == null || medRepo == null) {
            lastOrdonnanceError = "Dépendances manquantes (ordRepo=" + (ordRepo != null)
                    + ", presRepo=" + (presRepo != null) + ", medRepo=" + (medRepo != null) + ")";
            System.err.println(lastOrdonnanceError);
            return null;
        }
        String className = props.getProperty("service.ordonnance");
        String targetClass = (className == null || className.isBlank())
                ? OrdonnanceServiceImpl.class.getName()
                : className.trim();
        try {
            Class<?> clazz = Class.forName(targetClass);
            Constructor<?> ctor = clazz.getDeclaredConstructor(
                    OrdonnanceRepository.class,
                    PrescriptionRepository.class,
                    MedicamentRepository.class);
            ctor.setAccessible(true);
            Object instance = ctor.newInstance(ordRepo, presRepo, medRepo);
            if (!(instance instanceof OrdonnanceServiceImpl impl)) {
                lastOrdonnanceError = "Type incompatible : " + instance.getClass().getName();
                return null;
            }
            lastOrdonnanceError = null;
            return impl;
        } catch (Exception e) {
            Throwable cause = rootCause(e);
            lastOrdonnanceError = cause.getClass().getSimpleName() + " - " + cause.getMessage();
            System.err.println(lastOrdonnanceError);
            return null;
        }
    }

    private CertificatServiceImpl createCertificatService(
            Properties props,
            CertificatRepository certRepo
    ) {
        if (certRepo == null) {
            lastCertificatError = "certificatRepository est null (vérifiez dao.certificatDao et la table certificat)";
            System.err.println(lastCertificatError);
            return null;
        }
        String className = props.getProperty("service.certificat");
        String targetClass = (className == null || className.isBlank())
                ? CertificatServiceImpl.class.getName()
                : className.trim();
        try {
            Class<?> clazz = Class.forName(targetClass);
            Constructor<?> ctor = clazz.getDeclaredConstructor(CertificatRepository.class);
            ctor.setAccessible(true);
            Object instance = ctor.newInstance(certRepo);
            if (!(instance instanceof CertificatServiceImpl impl)) {
                lastCertificatError = "Type incompatible : " + instance.getClass().getName();
                return null;
            }
            lastCertificatError = null;
            return impl;
        } catch (Exception e) {
            Throwable cause = rootCause(e);
            lastCertificatError = cause.getClass().getSimpleName() + " - " + cause.getMessage();
            System.err.println(lastCertificatError);
            return null;
        }
    }

    private <T> T createOptionalService(Properties props, String propKey,
                                        Class<T> expectedType, Object repo, Connection conn) {
        String className = props.getProperty(propKey);
        if (className == null || className.isBlank()) {
            return null;
        }
        try {
            Class<?> clazz = Class.forName(className.trim());
            Object instance = null;
            if (repo != null) {
                for (Constructor<?> ctor : clazz.getDeclaredConstructors()) {
                    Class<?>[] params = ctor.getParameterTypes();
                    if (params.length == 1 && params[0].isInstance(repo)) {
                        ctor.setAccessible(true);
                        instance = ctor.newInstance(repo);
                        break;
                    }
                }
            }
            if (instance == null) {
                instance = tryConstructors(clazz,
                        new Class<?>[]{Connection.class},
                        new Object[]{conn},
                        new Class<?>[]{},
                        new Object[]{});
            }
            return expectedType.cast(instance);
        } catch (Exception e) {
            Throwable cause = rootCause(e);
            System.err.println("Avertissement : service optionnel non chargé (" + propKey + ") : "
                    + cause.getClass().getSimpleName() + " - " + cause.getMessage());
            return null;
        }
    }

    private Object tryConstructors(Class<?> clazz, Object... pairs) {
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            Class<?>[] paramTypes = (Class<?>[]) pairs[i];
            Object[] args = (Object[]) pairs[i + 1];
            try {
                Constructor<?> ctor = clazz.getDeclaredConstructor(paramTypes);
                ctor.setAccessible(true);
                return ctor.newInstance(args);
            } catch (NoSuchMethodException ignored) {
            } catch (Exception e) {
                Throwable cause = rootCause(e);
                System.err.println("Avertissement constructeur " + clazz.getSimpleName() + " : "
                        + cause.getClass().getSimpleName() + " - " + cause.getMessage());
            }
        }
        return null;
    }

    private PatientController createPatientController(
            Class<?> cPatientCtr,
            PatientService service,
            PatientRegistrationService registrationService,
            AntecedentService antecedentService,
            DossierMedicalService dossierMedicalService,
            OrdonnanceServiceImpl ordonnanceService,
            CertificatServiceImpl certificatService,
            MedicamentServiceImpl medicamentService
    ) throws Exception {
        try {
            Constructor<?> ctor = cPatientCtr.getDeclaredConstructor(
                    PatientService.class,
                    PatientRegistrationService.class,
                    AntecedentService.class,
                    DossierMedicalService.class,
                    OrdonnanceServiceImpl.class,
                    CertificatServiceImpl.class,
                    MedicamentServiceImpl.class);
            return (PatientController) ctor.newInstance(
                    service, registrationService, antecedentService, dossierMedicalService,
                    ordonnanceService, certificatService, medicamentService);
        } catch (NoSuchMethodException ignored) {
            Constructor<?> ctor = cPatientCtr.getDeclaredConstructor(
                    PatientService.class,
                    PatientRegistrationService.class,
                    AntecedentService.class,
                    DossierMedicalService.class);
            Object instance = ctor.newInstance(
                    service, registrationService, antecedentService, dossierMedicalService);
            if (instance instanceof PatientControllerImpl impl) {
                return impl;
            }
            return (PatientController) instance;
        }
    }

    public static ApplicationContext getInstance() {
        return INSTANCE;
    }

    public <T> T getBean(Class<T> beanClass) {
        Object objet = beansByClass.get(beanClass);
        return beanClass.cast(objet);
    }

    public boolean isReady() {
        return initializationError == null && connection != null
                && beansByClass.containsKey(LoginController.class);
    }

    public String getInitializationError() {
        return initializationError;
    }

    public String getLastOrdonnanceError() {
        return lastOrdonnanceError;
    }

    public String getLastCertificatError() {
        return lastCertificatError;
    }

    private String requiredProperty(Properties properties, String key) {
        String value = properties.getProperty(key);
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
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
    }

    private InputStream openExternalConfiguration() throws IOException {
        String configuredPath = System.getProperty(CONFIG_PROPERTY);
        if (configuredPath != null && !configuredPath.isBlank()) {
            return openRequired(Path.of(configuredPath),
                    "Le fichier indiqué par -D" + CONFIG_PROPERTY + " est introuvable");
        }

        Path workingDirectoryFile = Path.of(CONFIG_FILE).toAbsolutePath().normalize();
        if (Files.isRegularFile(workingDirectoryFile)) {
            return Files.newInputStream(workingDirectoryFile);
        }

        try {
            Path applicationLocation = Path.of(ApplicationContext.class
                    .getProtectionDomain().getCodeSource().getLocation().toURI());
            Path applicationDirectory = Files.isDirectory(applicationLocation)
                    ? applicationLocation
                    : applicationLocation.getParent();
            if (applicationDirectory != null) {
                Path jarDirectoryFile = applicationDirectory.resolve(CONFIG_FILE).normalize();
                if (Files.isRegularFile(jarDirectoryFile)) {
                    return Files.newInputStream(jarDirectoryFile);
                }
            }
        } catch (Exception ignored) {
        }

        Path developmentFile = Path.of("src", "main", "resources", CONFIG_FILE)
                .toAbsolutePath().normalize();
        if (Files.isRegularFile(developmentFile)) {
            return Files.newInputStream(developmentFile);
        }

        throw new IOException("Fichier " + CONFIG_FILE + " introuvable. "
                + "Placez-le à côté du JAR ou indiquez son chemin avec -D"
                + CONFIG_PROPERTY + "=/chemin/application.properties");
    }

    private InputStream openRequired(Path path, String message) throws IOException {
        Path normalizedPath = path.toAbsolutePath().normalize();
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
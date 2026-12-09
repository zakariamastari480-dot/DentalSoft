package ma.dentalPro.config;

import java.io.IOException;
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
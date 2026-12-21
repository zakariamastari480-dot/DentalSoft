package ma.dentalPro;

import java.lang.reflect.Constructor;
import javax.swing.*;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.config.BillingModuleContext;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.repository.billing.ChargeRepository;
import ma.dentalPro.repository.billing.FactureRepository;
import ma.dentalPro.repository.billing.PaiementRepository;
import ma.dentalPro.repository.billing.StatistiquesRepository;
import ma.dentalPro.service.billing.BillingIntegrationFacade;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.view.palette.alert.Alert;

public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            var context = ApplicationContext.getInstance();
            if (!context.isReady()) {
                Alert.error(null,
                        "DentalPro ne peut pas démarrer.\n\n"
                                + context.getInitializationError()
                                + "\n\nCorrigez application.properties, puis relancez l’application.");
                return;
            }

            UserPrincipal sessionActuelle = null;

            ChargeRepository chargeRepository = instancierClasse(ChargeRepository.class);
            FactureRepository factureRepository = instancierClasse(FactureRepository.class);
            PaiementRepository paiementRepository = instancierClasse(PaiementRepository.class);
            StatistiquesRepository statistiquesRepository = instancierClasse(StatistiquesRepository.class);

            Object consultationServiceOuMock = null;
            Object patientServiceOuMock = null;
            Object rdvServiceOuMock = null;

            BillingModuleContext billingContext = new BillingModuleContext(
                    sessionActuelle,
                    chargeRepository,
                    factureRepository,
                    paiementRepository,
                    statistiquesRepository,
                    consultationServiceOuMock,
                    patientServiceOuMock,
                    rdvServiceOuMock
            );

            BillingIntegrationFacade billingFacade = new BillingIntegrationFacade(billingContext);

            context.getBean(LoginController.class).showLoginView();
        });
    }

    private static <T> T instancierClasse(Class<T> clazz) {
        try {
            Constructor<T> ctor = clazz.getDeclaredConstructor();
            ctor.setAccessible(true);
            return ctor.newInstance();
        } catch (Exception e) {
            throw new IllegalStateException("Impossible d'instancier " + clazz.getName() + " avec un constructeur sans argument.", e);
        }
    }
}
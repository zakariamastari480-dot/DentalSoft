package ma.dentalPro.service.billing;

import ma.dentalPro.config.BillingModuleContext;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.billing.BillingSwingWorkerHelper;

import javax.swing.JButton;
import java.awt.Component;
import java.math.BigDecimal;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class BillingIntegrationFacade {

    private final BillingModuleContext context;

    public BillingIntegrationFacade(BillingModuleContext context) {
        this.context = context;
    }

    public UserPrincipal currentUser() {
        return context != null ? context.getUtilisateurConnecte() : null;
    }

    public void verifierAccesCaisse() {
        BillingSecurityGuard.verifierAccesFacturation(currentUser());
    }

    public void verifierAccesFinances() {
        BillingSecurityGuard.verifierAccesFinancesCabinet(currentUser());
    }

    public BigDecimal preparerPaiement(BigDecimal montantPaiement, BigDecimal resteAPayer) {
        verifierAccesCaisse();
        return MontantsFacturationRules.validerEtNormaliserPaiement(montantPaiement, resteAPayer);
    }

    public BigDecimal calculerSoldeTresorerie(BigDecimal recettes, BigDecimal charges) {
        verifierAccesFinances();
        return MontantsFacturationRules.calculerSoldeNet(recettes, charges);
    }

    public <T> void executerAsync(
            Component parent,
            JButton bouton,
            Supplier<T> action,
            Consumer<T> onSuccess
    ) {
        BillingSwingWorkerHelper.executerEnArrierePlan(parent, bouton, action, onSuccess);
    }

    public <T> long mesurerDashboard(String label, Supplier<T> action) {
        return DashboardBenchmarkRunner.executerEtMesurer(label, action);
    }
}
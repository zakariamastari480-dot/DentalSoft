package ma.dentalPro.config;

import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.repository.billing.ChargeRepository;
import ma.dentalPro.repository.billing.FactureRepository;
import ma.dentalPro.repository.billing.PaiementRepository;
import ma.dentalPro.repository.billing.StatistiquesRepository;

import java.util.Objects;

public class BillingModuleContext {

    private final UserPrincipal utilisateurConnecte;
    private final ChargeRepository chargeRepository;
    private final FactureRepository factureRepository;
    private final PaiementRepository paiementRepository;
    private final StatistiquesRepository statistiquesRepository;

    private final Object consultationServiceOrMock;
    private final Object patientServiceOrMock;
    private final Object rdvServiceOrMock;

    public BillingModuleContext(
            UserPrincipal utilisateurConnecte,
            ChargeRepository chargeRepository,
            FactureRepository factureRepository,
            PaiementRepository paiementRepository,
            StatistiquesRepository statistiquesRepository,
            Object consultationServiceOrMock,
            Object patientServiceOrMock,
            Object rdvServiceOrMock
    ) {
        this.utilisateurConnecte = utilisateurConnecte;
        this.chargeRepository = Objects.requireNonNull(chargeRepository, "ChargeRepository requis.");
        this.factureRepository = Objects.requireNonNull(factureRepository, "FactureRepository requis.");
        this.paiementRepository = Objects.requireNonNull(paiementRepository, "PaiementRepository requis.");
        this.statistiquesRepository = Objects.requireNonNull(statistiquesRepository, "StatistiquesRepository requis.");
        this.consultationServiceOrMock = consultationServiceOrMock;
        this.patientServiceOrMock = patientServiceOrMock;
        this.rdvServiceOrMock = rdvServiceOrMock;
    }

    public UserPrincipal getUtilisateurConnecte() {
        return utilisateurConnecte;
    }

    public String getRoleName() {
        return (utilisateurConnecte != null && utilisateurConnecte.role() != null)
                ? utilisateurConnecte.role().name()
                : null;
    }

    public ChargeRepository getChargeRepository() {
        return chargeRepository;
    }

    public FactureRepository getFactureRepository() {
        return factureRepository;
    }

    public PaiementRepository getPaiementRepository() {
        return paiementRepository;
    }

    public StatistiquesRepository getStatistiquesRepository() {
        return statistiquesRepository;
    }

    public Object getConsultationServiceOrMock() {
        return consultationServiceOrMock;
    }

    public Object getPatientServiceOrMock() {
        return patientServiceOrMock;
    }

    public Object getRdvServiceOrMock() {
        return rdvServiceOrMock;
    }
}
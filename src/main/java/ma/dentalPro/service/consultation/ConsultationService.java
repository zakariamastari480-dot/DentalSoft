package ma.dentalPro.service.consultation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.consultation.Acte;
import ma.dentalPro.domain.consultation.Consultation;
import ma.dentalPro.domain.consultation.Intervention;
import ma.dentalPro.domain.enums.StatutConsultation;
import ma.dentalPro.repository.consultation.ActeRepository;
import ma.dentalPro.repository.consultation.InterventionRepository;

public class ConsultationService {

    private final Connection connection;
    private final ActeRepository acteRepository;
    private final InterventionRepository interventionRepository;

    public ConsultationService(
            Connection connection,
            ActeRepository acteRepository,
            InterventionRepository interventionRepository) {
        this.connection = connection;
        this.acteRepository = acteRepository;
        this.interventionRepository = interventionRepository;
    }

    public Consultation ouvrirConsultationDepuisRdv(Long idDossier, Long idMedecin, Long idRdv, String motif)
            throws SQLException {
        if (idRdv != null && existeConsultationPourRdv(idRdv)) {
            throw new IllegalStateException("Une consultation existe déjà pour le RDV #" + idRdv);
        }

        String sql = """
                INSERT INTO consultations (
                    id_dossier, id_rdv, id_medecin, date_consultation, motif, statut
                ) VALUES (?, ?, ?, ?, ?, ?)
                """;
        LocalDateTime now = LocalDateTime.now();
        boolean prevAutoCommit = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            Long idGenere;
            try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, idDossier);
                if (idRdv != null) {
                    ps.setLong(2, idRdv);
                } else {
                    ps.setNull(2, Types.BIGINT);
                }
                ps.setLong(3, idMedecin);
                ps.setTimestamp(4, Timestamp.valueOf(now));
                ps.setString(5, motif);
                ps.setString(6, StatutConsultation.EN_COURS.name());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    idGenere = keys.next() ? keys.getLong(1) : null;
                }
            }
            connection.commit();

            return Consultation.builder()
                    .idConsultation(idGenere)
                    .idDossier(idDossier)
                    .idMedecin(idMedecin)
                    .idRdv(idRdv)
                    .dateConsultation(now)
                    .motif(motif)
                    .statut(StatutConsultation.EN_COURS)
                    .build();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(prevAutoCommit);
        }
    }

    public Intervention ajouterIntervention(
            Consultation consultation,
            Long idActe,
            Integer numeroDent,
            String zoneDentaire,
            int quantite,
            BigDecimal remise,
            String note) throws SQLException {
        verifierModifiable(consultation);
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité doit être strictement positive.");
        }

        Acte acte = acteRepository.findById(idActe)
                .orElseThrow(() -> new IllegalArgumentException("Acte introuvable : #" + idActe));

        BigDecimal prixUnitaire = acte.getTarifBase() != null ? acte.getTarifBase() : BigDecimal.ZERO;
        BigDecimal remiseVal = remise != null ? remise : BigDecimal.ZERO;
        if (remiseVal.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("La remise ne peut pas être négative.");
        }

        BigDecimal brut = prixUnitaire.multiply(BigDecimal.valueOf(quantite));
        if (remiseVal.compareTo(brut) > 0) {
            throw new IllegalArgumentException("La remise dépasse le montant brut de l'intervention.");
        }

        BigDecimal totalLigne = brut.subtract(remiseVal).setScale(2, RoundingMode.HALF_UP);

        Intervention intervention = Intervention.builder()
                .idConsultation(consultation.getIdConsultation())
                .idActe(idActe)
                .numeroDent(numeroDent)
                .zoneDentaire(zoneDentaire)
                .quantite(quantite)
                .prixApplique(prixUnitaire.setScale(2, RoundingMode.HALF_UP))
                .remise(remiseVal.setScale(2, RoundingMode.HALF_UP))
                .totalLigne(totalLigne)
                .note(note)
                .build();

        boolean prevAutoCommit = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            Intervention saved = interventionRepository.insert(intervention);
            connection.commit();
            return saved;
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(prevAutoCommit);
        }
    }

    public Consultation cloturerConsultation(Consultation consultation, String observation, String diagnostic)
            throws SQLException {
        verifierModifiable(consultation);

        String sql = """
                UPDATE consultations
                SET observation_clinique = ?, diagnostic = ?, statut = ?, date_cloture = ?
                WHERE id_consultation = ? AND statut = ?
                """;
        LocalDateTime dateCloture = LocalDateTime.now();
        boolean prevAutoCommit = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            int updated;
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, observation);
                ps.setString(2, diagnostic);
                ps.setString(3, StatutConsultation.CLOTUREE.name());
                ps.setTimestamp(4, Timestamp.valueOf(dateCloture));
                ps.setLong(5, consultation.getIdConsultation());
                ps.setString(6, StatutConsultation.EN_COURS.name());
                updated = ps.executeUpdate();
            }
            if (updated == 0) {
                throw new IllegalStateException("Clôture impossible : consultation déjà clôturée ou absente.");
            }
            connection.commit();

            consultation.setObservationClinique(observation);
            consultation.setDiagnostic(diagnostic);
            consultation.setStatut(StatutConsultation.CLOTUREE);
            consultation.setDateCloture(dateCloture);
            return consultation;
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(prevAutoCommit);
        }
    }

    public List<Intervention> chargerInterventions(Long idConsultation) throws SQLException {
        return interventionRepository.findByConsultationId(idConsultation);
    }

    private boolean existeConsultationPourRdv(Long idRdv) throws SQLException {
        String sql = "SELECT 1 FROM consultations WHERE id_rdv = ? LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, idRdv);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void verifierModifiable(Consultation consultation) {
        if (consultation == null || consultation.getIdConsultation() == null) {
            throw new IllegalStateException("Aucune consultation active.");
        }
        if (consultation.estCloturee()) {
            throw new IllegalStateException("Consultation clôturée : modification interdite.");
        }
    }
}
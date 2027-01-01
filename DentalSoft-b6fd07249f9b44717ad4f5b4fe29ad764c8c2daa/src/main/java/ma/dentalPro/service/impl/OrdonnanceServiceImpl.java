package ma.dentalPro.service.impl;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import ma.dentalPro.domain.Medicament;
import ma.dentalPro.domain.Ordonnance;
import ma.dentalPro.domain.Prescription;
import ma.dentalPro.repository.MedicamentRepository;
import ma.dentalPro.repository.OrdonnanceRepository;
import ma.dentalPro.repository.PrescriptionRepository;
import ma.dentalPro.service.OrdonnanceService;
import ma.dentalPro.shared.RoleGuard;

public class OrdonnanceServiceImpl implements OrdonnanceService {

    private final OrdonnanceRepository ordonnanceRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final MedicamentRepository medicamentRepository;

    public OrdonnanceServiceImpl(
            OrdonnanceRepository ordonnanceRepository,
            PrescriptionRepository prescriptionRepository,
            MedicamentRepository medicamentRepository
    ) {
        this.ordonnanceRepository = Objects.requireNonNull(ordonnanceRepository, "ordonnanceRepository ne doit pas être null");
        this.prescriptionRepository = Objects.requireNonNull(prescriptionRepository, "prescriptionRepository ne doit pas être null");
        this.medicamentRepository = Objects.requireNonNull(medicamentRepository, "medicamentRepository ne doit pas être null");
    }

    @Override
    public Ordonnance creerOrdonnance(Ordonnance ordonnance) {
        RoleGuard.requireMedicalWrite(RoleGuard.getCurrentRole());
        Objects.requireNonNull(ordonnance, "L'ordonnance ne doit pas être null");

        ordonnance.setId(null);
        if (ordonnance.getDateCreation() == null) {
            ordonnance.setDateCreation(LocalDate.now());
        }

        return ordonnanceRepository.save(ordonnance);
    }

    @Override
    public Ordonnance ajouterPrescription(Long ordonnanceId, Prescription prescription) {
        RoleGuard.requireMedicalWrite(RoleGuard.getCurrentRole());
        Objects.requireNonNull(ordonnanceId, "L'identifiant de l'ordonnance est obligatoire");
        Objects.requireNonNull(prescription, "La prescription ne doit pas être null");

        Ordonnance ordonnance = ordonnanceRepository.findById(ordonnanceId)
                .orElseThrow(() -> new IllegalArgumentException("Ordonnance introuvable : " + ordonnanceId));

        validerPrescription(prescription);

        prescription.setId(null);
        prescription.setOrdonnanceId(ordonnance.getId());
        prescriptionRepository.save(prescription);

        return ordonnance;
    }

    @Override
    public Ordonnance validerOrdonnance(Long ordonnanceId) {
        RoleGuard.requireMedicalWrite(RoleGuard.getCurrentRole());
        Objects.requireNonNull(ordonnanceId, "L'identifiant de l'ordonnance est obligatoire");

        Ordonnance ordonnance = ordonnanceRepository.findById(ordonnanceId)
                .orElseThrow(() -> new IllegalArgumentException("Ordonnance introuvable : " + ordonnanceId));

        List<Prescription> prescriptions = prescriptionRepository.findByOrdonnanceId(ordonnanceId);
        if (prescriptions == null || prescriptions.isEmpty()) {
            throw new IllegalStateException("RG-11 : L'ordonnance doit contenir au moins une prescription valide");
        }

        for (Prescription p : prescriptions) {
            validerPrescription(p);
        }

        return ordonnance;
    }

    @Override
    public Optional<Ordonnance> trouverParId(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return ordonnanceRepository.findById(id);
    }

    @Override
    public List<Ordonnance> listerParPatient(Long patientId) {
        Objects.requireNonNull(patientId, "patientId ne doit pas être null");
        return ordonnanceRepository.findByPatientId(patientId);
    }

    @Override
    public List<Ordonnance> listerParConsultation(Long consultationId) {
        Objects.requireNonNull(consultationId, "consultationId ne doit pas être null");
        return ordonnanceRepository.findByConsultationId(consultationId);
    }

    public List<Ordonnance> findAll() {
        return ordonnanceRepository.findAll();
    }

    @Override
    public void supprimerOrdonnance(Long id) {
        RoleGuard.requireMedicalWrite(RoleGuard.getCurrentRole());
        Objects.requireNonNull(id, "L'identifiant de l'ordonnance est obligatoire");
        ordonnanceRepository.deleteById(id);
    }

    @Override
    public byte[] genererPdf(Long ordonnanceId) {
        Objects.requireNonNull(ordonnanceId, "L'identifiant de l'ordonnance est obligatoire");

        Ordonnance ord = ordonnanceRepository.findById(ordonnanceId)
                .orElseThrow(() -> new IllegalArgumentException("Ordonnance introuvable : " + ordonnanceId));

        List<Prescription> prescriptions = prescriptionRepository.findByOrdonnanceId(ordonnanceId);

        StringBuilder lines = new StringBuilder();
        lines.append("DentalPro - Ordonnance #").append(ord.getId()).append(" | ");
        lines.append("Date: ").append(ord.getDateCreation()).append(" | ");
        lines.append("Dossier: ").append(ord.getDossierMedicalId()).append(" | ");
        lines.append("Remarques: ").append(nullToEmpty(ord.getRemarques())).append(" | ");
        lines.append("Prescriptions: ").append(prescriptions != null ? prescriptions.size() : 0);

        if (prescriptions != null) {
            for (Prescription p : prescriptions) {
                String medName = medicamentRepository.findById(p.getMedicamentId())
                        .map(Medicament::getNomCommercial)
                        .orElse("Med#" + p.getMedicamentId());
                lines.append(" || ")
                        .append(medName)
                        .append(" (x").append(p.getQuantite()).append(") - ")
                        .append(nullToEmpty(p.getPosologie()));
            }
        }

        return buildSimplePdf(lines.toString());
    }

    @Override
    public Path exporterPdfCompresse(Long ordonnanceId, Path dossierSortie) {
        Objects.requireNonNull(dossierSortie, "dossierSortie ne doit pas être null");
        byte[] pdfBytes = genererPdf(ordonnanceId);
        String baseName = "ordonnance_" + ordonnanceId;
        try {
            Files.createDirectories(dossierSortie);
            Path zipPath = dossierSortie.resolve(baseName + ".zip");
            try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
                zos.putNextEntry(new ZipEntry(baseName + ".pdf"));
                zos.write(pdfBytes);
                zos.closeEntry();
            }
            return zipPath;
        } catch (IOException e) {
            throw new UncheckedIOException("Erreur lors de la compression PDF en ZIP", e);
        }
    }

    private void validerPrescription(Prescription prescription) {
        Long medicamentId = prescription.getMedicamentId();
        if (medicamentId == null) {
            throw new IllegalArgumentException("Le médicament de la prescription est obligatoire");
        }

        Medicament med = medicamentRepository.findById(medicamentId)
                .orElseThrow(() -> new IllegalArgumentException("Médicament introuvable : " + medicamentId));

        if (!med.isActif()) {
            throw new IllegalStateException("BF-25 : Le médicament '" + med.getNomCommercial() + "' est archivé/inactif");
        }

        if (prescription.getQuantite() <= 0) {
            throw new IllegalArgumentException("La quantité prescrite doit être supérieure à 0");
        }
        if (prescription.getPosologie() == null || prescription.getPosologie().isBlank()) {
            throw new IllegalArgumentException("La posologie est obligatoire");
        }
    }

    private static String nullToEmpty(String text) {
        return text == null ? "" : text;
    }

    private static String escapePdf(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)")
                .replaceAll("[\\r\\n]+", " ");
    }

    private static byte[] buildSimplePdf(String text) {
        String streamContent = "BT /F1 11 Tf 40 760 Td 14 TL (" + escapePdf(text) + ") Tj ET";
        byte[] streamBytes = streamContent.getBytes(StandardCharsets.ISO_8859_1);

        String pdf = "%PDF-1.4\n"
                + "1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n"
                + "2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n"
                + "3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                + "/Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >> endobj\n"
                + "4 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n"
                + "5 0 obj << /Length " + streamBytes.length + " >> stream\n"
                + streamContent + "\n"
                + "endstream endobj\n"
                + "xref\n0 6\n0000000000 65535 f \n"
                + "trailer << /Size 6 /Root 1 0 R >>\nstartxref\n0\n%%EOF\n";
        return pdf.getBytes(StandardCharsets.ISO_8859_1);
    }
}
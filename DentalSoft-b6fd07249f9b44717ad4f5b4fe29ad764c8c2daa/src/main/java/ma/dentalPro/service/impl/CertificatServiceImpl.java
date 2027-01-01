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
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import ma.dentalPro.domain.Certificat;
import ma.dentalPro.repository.CertificatRepository;
import ma.dentalPro.service.CertificatService;
import ma.dentalPro.shared.RoleGuard;

public class CertificatServiceImpl implements CertificatService {

    private static final Logger LOGGER = Logger.getLogger(CertificatServiceImpl.class.getName());

    private final CertificatRepository certificatRepository;

    public CertificatServiceImpl(CertificatRepository certificatRepository) {
        this.certificatRepository = Objects.requireNonNull(
                certificatRepository,
                "certificatRepository ne doit pas etre null"
        );
    }

    @Override
    public Certificat creerCertificat(Certificat certificat) {
        RoleGuard.requireMedicalWrite(RoleGuard.getCurrentRole());
        validerCertificat(certificat);
        certificat.setId(null);
        if (certificat.getDateEmission() == null) {
            certificat.setDateEmission(LocalDate.now());
        }
        Certificat saved = certificatRepository.save(certificat);
        LOGGER.log(Level.INFO, "Certificat cree id={0}, dossier={1}",
                new Object[]{saved.getId(), saved.getDossierMedicalId()});
        return saved;
    }

    @Override
    public Certificat modifierCertificat(Long id, Certificat certificat) {
        RoleGuard.requireMedicalWrite(RoleGuard.getCurrentRole());
        Objects.requireNonNull(id, "L'identifiant du certificat est obligatoire");
        validerCertificat(certificat);

        Certificat existant = certificatRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Certificat introuvable : " + id));

        existant.setDateEmission(
                certificat.getDateEmission() != null ? certificat.getDateEmission() : existant.getDateEmission()
        );
        existant.setDureeReposJours(certificat.getDureeReposJours());
        existant.setMotif(certificat.getMotif());
        if (certificat.getDossierMedicalId() != null) {
            existant.setDossierMedicalId(certificat.getDossierMedicalId());
        }

        return certificatRepository.save(existant);
    }

    @Override
    public Optional<Certificat> trouverParId(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return certificatRepository.findById(id);
    }

    @Override
    public List<Certificat> listerParPatient(Long patientId) {
        if (patientId == null) {
            return List.of();
        }
        return certificatRepository.findAll().stream()
                .filter(c -> Objects.equals(c.getDossierMedicalId(), patientId))
                .toList();
    }

    @Override
    public List<Certificat> listerParConsultation(Long consultationId) {
        if (consultationId == null) {
            return List.of();
        }
        return certificatRepository.findAll().stream()
                .filter(c -> Objects.equals(c.getDossierMedicalId(), consultationId))
                .toList();
    }

    public List<Certificat> findAll() {
        return certificatRepository.findAll();
    }

    @Override
    public void supprimerCertificat(Long id) {
        RoleGuard.requireMedicalWrite(RoleGuard.getCurrentRole());
        Objects.requireNonNull(id, "L'identifiant du certificat est obligatoire");
        certificatRepository.deleteById(id);
    }

    @Override
    public byte[] genererPdf(Long certificatId) {
        Objects.requireNonNull(certificatId, "L'identifiant du certificat est obligatoire");

        Certificat cert = certificatRepository.findById(certificatId)
                .orElseThrow(() -> new IllegalArgumentException("Certificat introuvable : " + certificatId));

        String line = "DentalPro - Certificat #" + cert.getId()
                + " | Date emission: " + cert.getDateEmission()
                + " | Dossier: " + cert.getDossierMedicalId()
                + " | Repos: " + cert.getDureeReposJours() + " jours"
                + " | Motif: " + nullToEmpty(cert.getMotif());

        return buildSimplePdf(line);
    }

    @Override
    public Path exporterPdfCompresse(Long certificatId, Path dossierSortie) {
        Objects.requireNonNull(dossierSortie, "dossierSortie ne doit pas etre null");
        byte[] pdfBytes = genererPdf(certificatId);
        String baseName = "certificat_" + certificatId;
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

    private void validerCertificat(Certificat certificat) {
        Objects.requireNonNull(certificat, "Le certificat ne doit pas etre null");
        if (certificat.getDureeReposJours() < 0) {
            throw new IllegalArgumentException("La duree de repos ne peut pas etre negative");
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
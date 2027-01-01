package ma.dentalPro.service;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import ma.dentalPro.domain.Certificat;

public interface CertificatService {
    Certificat creerCertificat(Certificat certificat); // BF-27: dateFin >= dateDebut
    Certificat modifierCertificat(Long id, Certificat certificat);
    Optional<Certificat> trouverParId(Long id);
    List<Certificat> listerParPatient(Long patientId);
    List<Certificat> listerParConsultation(Long consultationId);
    void supprimerCertificat(Long id);

    // Export PDF + compression (ZIP)
    byte[] genererPdf(Long certificatId);
    Path exporterPdfCompresse(Long certificatId, Path dossierSortie);
}
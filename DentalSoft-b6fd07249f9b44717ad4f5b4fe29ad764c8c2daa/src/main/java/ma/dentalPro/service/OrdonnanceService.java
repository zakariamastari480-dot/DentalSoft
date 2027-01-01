package ma.dentalPro.service;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import ma.dentalPro.domain.Ordonnance;
import ma.dentalPro.domain.Prescription;

public interface OrdonnanceService {
    Ordonnance creerOrdonnance(Ordonnance ordonnance);
    Ordonnance ajouterPrescription(Long ordonnanceId, Prescription prescription);
    Ordonnance validerOrdonnance(Long ordonnanceId); // RG-11: >= 1 prescription valide + médicaments actifs
    Optional<Ordonnance> trouverParId(Long id);
    List<Ordonnance> listerParPatient(Long patientId);
    List<Ordonnance> listerParConsultation(Long consultationId);
    void supprimerOrdonnance(Long id);

    // Export PDF + compression (ZIP)
    byte[] genererPdf(Long ordonnanceId);
    Path exporterPdfCompresse(Long ordonnanceId, Path dossierSortie);
}
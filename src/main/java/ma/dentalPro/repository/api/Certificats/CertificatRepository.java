package ma.dentalPro.repository.api.Certificats;

import ma.dentalPro.domain.Certificats.Certificat;
import ma.dentalPro.repository.api.CrudRepo;

import java.time.LocalDate;
import java.util.List;

public interface CertificatRepository extends CrudRepo<Certificat, Long> {
    List<Certificat> findByDossierMedicalId(Long dossierMedicalId);
    List<Certificat> findByDateDebutBetween(LocalDate start, LocalDate end);
}
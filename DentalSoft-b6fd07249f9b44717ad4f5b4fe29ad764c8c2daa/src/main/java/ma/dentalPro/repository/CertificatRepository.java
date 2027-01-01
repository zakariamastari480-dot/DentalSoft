package ma.dentalPro.repository;

import ma.dentalPro.domain.Certificat;
import java.util.List;
import java.util.Optional;

public interface CertificatRepository {
    Certificat save(Certificat certificat);
    Optional<Certificat> findById(Long id);
    List<Certificat> findByPatientId(Long patientId);
    List<Certificat> findAll();
    Certificat update(Certificat certificat);
    void deleteById(Long id);
}
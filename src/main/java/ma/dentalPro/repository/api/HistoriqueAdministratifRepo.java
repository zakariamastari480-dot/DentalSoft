package ma.dentalPro.repository.api;

import java.util.List;
import ma.dentalPro.domain.HistoriqueAdministratif;

public interface HistoriqueAdministratifRepo {
    List<HistoriqueAdministratif> findByPatientId(Long idPatient);
    HistoriqueAdministratif save(HistoriqueAdministratif entry);
}
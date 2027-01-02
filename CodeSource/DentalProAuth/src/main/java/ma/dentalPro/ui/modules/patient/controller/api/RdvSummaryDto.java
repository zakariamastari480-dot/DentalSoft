package ma.dentalPro.ui.modules.patient.controller.api;

import java.util.List;

public class RdvSummaryDto {
    public List<?> getRendezVousByPatient(Long idPatient) {
        if (idPatient == null) {
            return List.of();
        }
        return List.of();
    }
}

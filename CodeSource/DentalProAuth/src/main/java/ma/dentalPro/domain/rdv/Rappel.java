package ma.dentalPro.domain.rdv;

import java.time.LocalDateTime;
import java.util.Objects;

public class Rappel {
    private Long idRappel;
    private Long idRdv;
    private String canal;
    private LocalDateTime dateEnvoi;
    private boolean envoye;
    private String message;

    public Rappel() {
    }

    public Rappel(Long idRappel, Long idRdv, String canal, LocalDateTime dateEnvoi, boolean envoye, String message) {
        this.idRappel = idRappel;
        this.idRdv = idRdv;
        this.canal = canal;
        this.dateEnvoi = dateEnvoi;
        this.envoye = envoye;
        this.message = message;
    }

    public Long getIdRappel() { return idRappel; }
    public void setIdRappel(Long idRappel) { this.idRappel = idRappel; }

    public Long getIdRdv() { return idRdv; }
    public void setIdRdv(Long idRdv) { this.idRdv = idRdv; }

    public String getCanal() { return canal; }
    public void setCanal(String canal) { this.canal = canal; }

    public LocalDateTime getDateEnvoi() { return dateEnvoi; }
    public void setDateEnvoi(LocalDateTime dateEnvoi) { this.dateEnvoi = dateEnvoi; }

    public boolean isEnvoye() { return envoye; }
    public void setEnvoye(boolean envoye) { this.envoye = envoye; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Rappel rappel)) return false;
        return Objects.equals(idRappel, rappel.idRappel);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(idRappel);
    }
}
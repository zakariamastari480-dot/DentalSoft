package ma.dentalPro.service.api;

import ma.dentalPro.domain.Certificats.Certificat;
import java.util.List;

public interface CertificatService {
    void ajouter(Certificat certificat) throws Exception;
    void modifier(Certificat certificat) throws Exception;
    void supprimer(Long id) throws Exception;
    Certificat chercherParId(Long id) throws Exception;
    List<Certificat> listerTout() throws Exception;
}
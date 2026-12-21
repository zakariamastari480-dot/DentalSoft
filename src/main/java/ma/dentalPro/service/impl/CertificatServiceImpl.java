package ma.dentalPro.service.impl;

import ma.dentalPro.domain.Certificats.Certificat;
import ma.dentalPro.repository.mySql.Certificats.CertificatRepositoryImpl;
import ma.dentalPro.service.api.CertificatService;

import java.util.List;

public class CertificatServiceImpl implements CertificatService {

    private final CertificatRepositoryImpl certificatRepository;

    public CertificatServiceImpl(CertificatRepositoryImpl certificatRepository) {
        this.certificatRepository = certificatRepository;
    }

    @Override
    public void ajouter(Certificat certificat) throws Exception {
        if (certificat == null) {
            throw new IllegalArgumentException("الشهادة ما خاصهاش تكون خاوية");
        }
        certificatRepository.save(certificat);
    }

    @Override
    public void modifier(Certificat certificat) throws Exception {
        if (certificat == null || certificat.getId() == null) {
            throw new IllegalArgumentException("معلومات الشهادة غير كاملة");
        }
        boolean updated = certificatRepository.update(certificat);
        if (!updated) {
            throw new Exception("ما تمش تحديث الشهادة، يمكن ما كايناش فـ القاعدة");
        }
    }

    @Override
    public void supprimer(Long id) throws Exception {
        if (id == null) {
            throw new IllegalArgumentException("معرف الشهادة مطلوب");
        }
        boolean deleted = certificatRepository.deleteById(id);
        if (!deleted) {
            throw new Exception("ما تمش حذف الشهادة");
        }
    }

    @Override
    public Certificat chercherParId(Long id) throws Exception {
        if (id == null) {
            throw new IllegalArgumentException("معرف الشهادة مطلوب");
        }
        Certificat certificat = certificatRepository.findById(id);
        if (certificat == null) {
            throw new Exception("الشهادة بالمعرف " + id + " ما ملقاتش");
        }
        return certificat;
    }

    @Override
    public List<Certificat> listerTout() throws Exception {
        return certificatRepository.findAll();
    }
}
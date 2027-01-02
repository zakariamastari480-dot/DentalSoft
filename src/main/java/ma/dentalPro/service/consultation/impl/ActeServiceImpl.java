package ma.dentalPro.service.consultation.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import ma.dentalPro.domain.consultation.Acte;
import ma.dentalPro.repository.api.consultation.ActeRepo;
import ma.dentalPro.service.consultation.api.ActeService;
import ma.dentalPro.service.shared.exception.ServiceException;public class ActeServiceImpl implements ActeService {

    private final ActeRepo acteRepo;

    public ActeServiceImpl(ActeRepo acteRepo) {
        this.acteRepo = Objects.requireNonNull(acteRepo, "ActeRepo est obligatoire");
    }

    @Override
    public List<Acte> listerTousLesActes() {
        verifierAccesLectureActes();
        return acteRepo.findAll();
    }

    @Override
    public List<Acte> listerActesActifs() {
        verifierAccesLectureActes();
        return acteRepo.findActifs();
    }

    @Override
    public List<Acte> rechercherActes(String motCle) {
        verifierAccesLectureActes();
        return acteRepo.searchByLibelleOrCategorie(motCle);
    }

    @Override
    public Acte trouverActeParId(Long idActe) {
        verifierAccesLectureActes();
        if (idActe == null) {
            throw new ServiceException("L'identifiant de l'acte est obligatoire");
        }
        return acteRepo.findById(idActe);
    }

    @Override
    public Acte creerActe(String code, String libelle, String categorie, BigDecimal tarifBase, boolean acteGlobal) {
        verifierDroitsMedecinActes();
        validerChampsActe(libelle, categorie, tarifBase);

        String codeNormalise = (code == null || code.isBlank()) ? null : code.trim();
        if (codeNormalise != null && acteRepo.findByCode(codeNormalise) != null) {
            throw new ServiceException("Un acte avec ce code existe déjà : " + codeNormalise);
        }

        Acte acte = Acte.builder()
                .code(codeNormalise)
                .libelle(libelle.trim())
                .categorie(categorie.trim())
                .tarifBase(tarifBase.setScale(2, RoundingMode.HALF_UP))
                .acteGlobal(acteGlobal)
                .actif(true)
                .build();

        return acteRepo.save(acte);
    }

    @Override
    public Acte modifierActe(Acte acte) {
        verifierDroitsMedecinActes();
        if (acte == null || acte.getIdActe() == null) {
            throw new ServiceException("L'acte à modifier est invalide");
        }
        validerChampsActe(acte.getLibelle(), acte.getCategorie(), acte.getTarifBase());

        Acte existant = acteRepo.findById(acte.getIdActe());
        if (existant == null) {
            throw new ServiceException("Acte introuvable : " + acte.getIdActe());
        }

        if (acte.getCode() != null && !acte.getCode().isBlank()) {
            Acte memeCode = acteRepo.findByCode(acte.getCode().trim());
            if (memeCode != null && !memeCode.getIdActe().equals(acte.getIdActe())) {
                throw new ServiceException("Ce code d'acte est déjà utilisé par un autre acte");
            }
        }

        acte.setLibelle(acte.getLibelle().trim());
        acte.setCategorie(acte.getCategorie().trim());
        acte.setTarifBase(acte.getTarifBase().setScale(2, RoundingMode.HALF_UP));

        boolean maj = acteRepo.update(acte);
        if (!maj) {
            throw new ServiceException("Échec de la mise à jour de l'acte");
        }
        return acteRepo.findById(acte.getIdActe());
    }

    @Override
    public boolean activerOuDesactiverActe(Long idActe, boolean actif) {
        verifierDroitsMedecinActes();
        if (idActe == null) {
            throw new ServiceException("L'identifiant de l'acte est obligatoire");
        }
        Acte acte = acteRepo.findById(idActe);
        if (acte == null) {
            throw new ServiceException("Acte introuvable : " + idActe);
        }
        acte.setActif(actif);
        return acteRepo.update(acte);
    }

    private void validerChampsActe(String libelle, String categorie, BigDecimal tarifBase) {
        if (libelle == null || libelle.isBlank()) {
            throw new ServiceException("Le libellé de l'acte est obligatoire");
        }
        if (categorie == null || categorie.isBlank()) {
            throw new ServiceException("La catégorie de l'acte est obligatoire");
        }
        if (tarifBase == null || tarifBase.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("Le tarif de base doit être supérieur ou égal à 0");
        }
    }

    private void verifierAccesLectureActes() {
        // À brancher sur la session/droits de l'équipe dès intégration complète
    }

    private void verifierDroitsMedecinActes() {
        // À brancher sur le contrôle des droits MÉDECIN (BNF-01 / RG-02)
    }
}
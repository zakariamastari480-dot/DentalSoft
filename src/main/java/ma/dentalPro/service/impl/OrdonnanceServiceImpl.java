package ma.dentalPro.service.impl;
import ma.dentalPro.domain.ordonnances.Ordonnance;
import java.util.List;
import ma.dentalPro.domain.ordonnances.Ordonnance;
import ma.dentalPro.repository.mySql.Ordonnances.OrdonnanceRepositoryImpl;
import ma.dentalPro.service.ordonnance.OrdonnanceService;

public class OrdonnanceServiceImpl implements OrdonnanceService {

    private final OrdonnanceRepositoryImpl ordonnanceRepository;

    public OrdonnanceServiceImpl(OrdonnanceRepositoryImpl ordonnanceRepository) {
        this.ordonnanceRepository = ordonnanceRepository;
    }

    @Override
    public void ajouter(Ordonnance ordonnance) throws Exception {
        if (ordonnance == null) {
            throw new IllegalArgumentException("L'ordonnance ne doit pas être nulle.");
        }
        ordonnanceRepository.save(ordonnance);
    }

    @Override
    public void modifier(Ordonnance ordonnance) throws Exception {
        if (ordonnance == null || ordonnance.getId() == null) {
            throw new IllegalArgumentException("Informations de l'ordonnance incomplètes.");
        }
        boolean updated = ordonnanceRepository.update(ordonnance);
        if (!updated) {
            throw new Exception("Mise à jour impossible : ordonnance introuvable.");
        }
    }

    @Override
    public void supprimer(Long id) throws Exception {
        if (id == null) {
            throw new IllegalArgumentException("L'identifiant de l'ordonnance est obligatoire.");
        }
        boolean deleted = ordonnanceRepository.deleteById(id);
        if (!deleted) {
            throw new Exception("Suppression impossible : ordonnance introuvable.");
        }
    }

    @Override
    public Ordonnance chercherParId(Long id) throws Exception {
        if (id == null) {
            throw new IllegalArgumentException("L'identifiant de l'ordonnance est obligatoire.");
        }
        Ordonnance ordonnance = ordonnanceRepository.findById(id);
        if (ordonnance == null) {
            throw new Exception("Aucune ordonnance trouvée avec l'id : " + id);
        }
        return ordonnance;
    }

    @Override
    public List<Ordonnance> listerTout() throws Exception {
        return ordonnanceRepository.findAll();
    }
}
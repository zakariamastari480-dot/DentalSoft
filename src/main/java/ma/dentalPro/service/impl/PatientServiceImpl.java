package ma.dentalPro.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.dentalPro.domain.GroupeSanguin;
import ma.dentalPro.domain.HistoriqueAdministratif;
import ma.dentalPro.domain.PageResult;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.domain.PatientRechercheCritere;
import ma.dentalPro.domain.RoleUtilisateur;
import ma.dentalPro.repository.api.HistoriqueAdministratifRepo;
import ma.dentalPro.repository.api.PatientRepo;
import ma.dentalPro.service.api.PatientService;
import ma.dentalPro.shared.ValidationException;
import ma.dentalPro.shared.Validator;

@RequiredArgsConstructor
public class PatientServiceImpl implements PatientService {

    private final PatientRepo repo;
    private final HistoriqueAdministratifRepo historiqueRepo;

    public PatientServiceImpl(PatientRepo repo) {
        this.repo = repo;
        this.historiqueRepo = null;
    }

    void valider(Patient patient) {
        if (patient == null) {
            throw new ValidationException("Le patient ne peut pas être null.");
        }
        Validator.required(patient.getNom(), "Nom");
        Validator.required(patient.getPrenom(), "Prénom");
        patient.setNom(patient.getNom().trim());
        patient.setPrenom(patient.getPrenom().trim());

        var naissance = patient.getDateNaissance();
        if (naissance == null) {
            throw new ValidationException("La date de naissance est obligatoire.");
        }
        if (naissance.isAfter(LocalDate.now())) {
            throw new ValidationException("La date de naissance ne peut pas être dans le futur.");
        }
        if (Patient.calculerAge(naissance, LocalDate.now()) > 120) {
            throw new ValidationException("La date de naissance n'est pas réaliste (âge > 120 ans).");
        }

        patient.setEmail(nettoyer(patient.getEmail()));
        patient.setTelephone(nettoyer(patient.getTelephone()));
        patient.setCin(nettoyer(patient.getCin()));
        patient.setAdresse(nettoyer(patient.getAdresse()));
        patient.setProfession(nettoyer(patient.getProfession()));
        patient.setNumeroAssurance(nettoyer(patient.getNumeroAssurance()));
        patient.setContactUrgenceNom(nettoyer(patient.getContactUrgenceNom()));
        patient.setContactUrgenceTelephone(nettoyer(patient.getContactUrgenceTelephone()));
        if (patient.getGroupeSanguin() == null) {
            patient.setGroupeSanguin(GroupeSanguin.INCONNU);
        }

        if (patient.getEmail() != null && !Validator.isEmail(patient.getEmail())) {
            throw new ValidationException("L'email n'est pas valide.");
        }
        if (patient.getTelephone() != null && !Validator.isTelephone(patient.getTelephone())) {
            throw new ValidationException("Le téléphone n'est pas valide (ex : 0612345678 ou +212612345678).");
        }
        if (patient.getContactUrgenceTelephone() != null
                && !Validator.isTelephone(patient.getContactUrgenceTelephone())) {
            throw new ValidationException("Le téléphone du contact d'urgence n'est pas valide.");
        }
        if (patient.getCin() != null && patient.getCin().length() > 20) {
            throw new ValidationException("Le CIN est trop long (20 caractères maximum).");
        }
    }

    private static String nettoyer(String texte) {
        return texte == null || texte.isBlank() ? null : texte.trim();
    }

    @Override
    public List<Patient> getPatientsSortedByName() {
        return repo.findAll().stream()
                .sorted(Comparator.comparing(
                        Patient::getNom,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)
                ).thenComparing(Patient::getIdPatient, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    @Override
    public Patient findById(Long idPatient) {
        if (idPatient == null || idPatient <= 0) {
            throw new ValidationException("L'identifiant du patient est invalide.");
        }
        return repo.findById(idPatient);
    }

    @Override
    public Patient save(Patient patient) {
        valider(patient);
        return repo.save(patient);
    }

    @Override
    public boolean update(Patient patient) {
        valider(patient);
        boolean ok = repo.update(patient);
        if (ok) {
            enregistrerActionAdministrative(patient.getIdPatient(), "MODIFICATION",
                    "Mise à jour des informations du patient", RoleUtilisateur.SECRETAIRE);
        }
        return ok;
    }

    @Override
    public boolean delete(Patient patient) {
        if (patient == null || patient.getIdPatient() == null) {
            throw new ValidationException("Le patient ou son identifiant est requis pour la suppression.");
        }
        return repo.delete(patient);
    }

    @Override
    public boolean deleteById(Long idPatient) {
        if (idPatient == null || idPatient <= 0) {
            throw new ValidationException("L'identifiant du patient est invalide.");
        }
        return repo.deleteById(idPatient);
    }

    @Override
    public List<Patient> findByNomLike(String nom) {
        String recherche = nom == null ? "" : nom.trim().toLowerCase();
        return repo.findAll().stream()
                .filter(p -> p.getNom() != null && p.getNom().toLowerCase().contains(recherche))
                .toList();
    }

    @Override
    public List<Patient> rechercher(String motCle) {
        if (Validator.isBlank(motCle)) {
            return getPatientsSortedByName();
        }
        return repo.rechercher(motCle);
    }

    @Override
    public PageResult<Patient> rechercherPagine(PatientRechercheCritere critere) {
        return repo.rechercherPagine(critere);
    }

    @Override
    public boolean rattacherMutuelle(Long idPatient, Long idMutuelle) {
        if (idPatient == null || idPatient <= 0) {
            throw new ValidationException("L'identifiant du patient est invalide.");
        }
        boolean ok = repo.updateMutuelle(idPatient, idMutuelle);
        if (ok) {
            String details = idMutuelle == null ? "Détachement de la mutuelle" : "Rattachement mutuelle #" + idMutuelle;
            enregistrerActionAdministrative(idPatient, "MUTUELLE", details, RoleUtilisateur.SECRETAIRE);
        }
        return ok;
    }

    @Override
    public boolean archiver(Long idPatient) {
        verifierId(idPatient);
        boolean ok = repo.archiver(idPatient);
        if (ok) {
            enregistrerActionAdministrative(idPatient, "ARCHIVAGE",
                    "Patient archivé (plus de nouveau RDV)", RoleUtilisateur.SECRETAIRE);
        }
        return ok;
    }

    @Override
    public boolean desarchiver(Long idPatient) {
        verifierId(idPatient);
        boolean ok = repo.desarchiver(idPatient);
        if (ok) {
            enregistrerActionAdministrative(idPatient, "DESARCHIVAGE",
                    "Patient désarchivé", RoleUtilisateur.SECRETAIRE);
        }
        return ok;
    }

    @Override
    public boolean peutPrendreRendezVous(Long idPatient) {
        var patient = findById(idPatient);
        if (patient == null) {
            throw new ValidationException("Patient introuvable : " + idPatient);
        }
        return !patient.isArchive();
    }

    @Override
    public List<HistoriqueAdministratif> getHistoriqueAdministratif(Long idPatient) {
        verifierId(idPatient);
        if (historiqueRepo == null) {
            return List.of();
        }
        return historiqueRepo.findByPatientId(idPatient);
    }

    @Override
    public void enregistrerActionAdministrative(Long idPatient, String action, String details, RoleUtilisateur role) {
        if (historiqueRepo == null || idPatient == null) {
            return;
        }
        historiqueRepo.save(HistoriqueAdministratif.builder()
                .idPatient(idPatient)
                .action(action)
                .details(details)
                .auteurRole(role == null ? RoleUtilisateur.SECRETAIRE.name() : role.name())
                .dateAction(LocalDateTime.now())
                .build());
    }

    private static void verifierId(Long idPatient) {
        if (idPatient == null || idPatient <= 0) {
            throw new ValidationException("L'identifiant du patient est invalide.");
        }
    }
}
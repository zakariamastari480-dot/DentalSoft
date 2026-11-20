package ma.dentalPro.service.impl;

import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.repository.api.PatientRepo;
import ma.dentalPro.service.api.PatientService;
import ma.dentalPro.shared.ValidationException;
import ma.dentalPro.shared.Validator;

@RequiredArgsConstructor
public class PatientServiceImpl implements PatientService {

    private final PatientRepo repo;

    void valider(Patient patient) {
        if (patient == null) {
            throw new ValidationException("Le patient ne peut pas être null.");
        }
        Validator.required(patient.getNom(), "Nom du patient");
    }

    @Override
    public List<Patient> getPatientsSortedByName() {
        return repo.findAll().stream()
                .sorted(Comparator.comparing(
                        Patient::getNom,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)
                ))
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
        return repo.update(patient);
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
    public boolean rattacherMutuelle(Long idPatient, Long idMutuelle) {
        if (idPatient == null || idPatient <= 0) {
            throw new ValidationException("L'identifiant du patient est invalide.");
        }
        return repo.updateMutuelle(idPatient, idMutuelle);
    }
}
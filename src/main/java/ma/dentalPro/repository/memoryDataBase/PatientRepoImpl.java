package ma.dentalPro.repository.memoryDataBase;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import ma.dentalPro.domain.PageResult;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.domain.PatientRechercheCritere;
import ma.dentalPro.repository.api.PatientRepo;

public class PatientRepoImpl implements PatientRepo {

    private final List<Patient> patients = new ArrayList<>();
    private long nextId = 1L;

    @Override
    public List<Patient> findAll() {
        return new ArrayList<>(patients);
    }

    @Override
    public Patient findById(Long identity) {
        if (identity == null) {
            return null;
        }
        return patients.stream()
                .filter(p -> identity.equals(p.getIdPatient()))
                .findFirst()
                .orElse(null);
    }

    @Override
    public Patient save(Patient newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException("Le patient ne peut pas être null");
        }
        if (newElement.getIdPatient() == null) {
            newElement.setIdPatient(nextId++);
        }
        patients.removeIf(p -> newElement.getIdPatient().equals(p.getIdPatient()));
        patients.add(newElement);
        return newElement;
    }

    @Override
    public boolean update(Patient newValuesElement) {
        if (newValuesElement == null || newValuesElement.getIdPatient() == null) {
            return false;
        }
        for (int i = 0; i < patients.size(); i++) {
            if (newValuesElement.getIdPatient().equals(patients.get(i).getIdPatient())) {
                patients.set(i, newValuesElement);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean delete(Patient element) {
        return element != null && deleteById(element.getIdPatient());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) {
            return false;
        }
        return patients.removeIf(p -> identity.equals(p.getIdPatient()));
    }

    @Override
    public List<Patient> findByNomLike(String mc) {
        String q = mc == null ? "" : mc.trim().toLowerCase();
        return patients.stream()
                .filter(p -> p.getNom() != null && p.getNom().toLowerCase().contains(q))
                .sorted(Comparator.comparing(Patient::getNom, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                        .thenComparing(Patient::getIdPatient, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    @Override
    public List<Patient> rechercher(String motCle) {
        String q = motCle == null ? "" : motCle.trim().toLowerCase();
        if (q.isEmpty()) {
            return findAll();
        }
        Long idExact = null;
        try {
            idExact = Long.parseLong(q);
        } catch (NumberFormatException ignored) {
        }
        Long finalId = idExact;
        return patients.stream()
                .filter(p -> (finalId != null && finalId.equals(p.getIdPatient()))
                        || (p.getNom() != null && p.getNom().toLowerCase().contains(q))
                        || (p.getPrenom() != null && p.getPrenom().toLowerCase().contains(q))
                        || (p.getTelephone() != null && p.getTelephone().toLowerCase().contains(q)))
                .sorted(Comparator.comparing(Patient::getNom, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                        .thenComparing(Patient::getPrenom, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                        .thenComparing(Patient::getIdPatient, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    @Override
    public PageResult<Patient> rechercherPagine(PatientRechercheCritere critere) {
        PatientRechercheCritere c = critere == null ? new PatientRechercheCritere() : critere;
        int taille = c.getTaillePage() <= 0 ? 15 : c.getTaillePage();
        int page = Math.max(0, c.getPage());

        String q = c.getRecherche() == null ? "" : c.getRecherche().trim().toLowerCase();
        Long idExact = null;
        if (!q.isEmpty()) {
            try {
                idExact = Long.parseLong(q);
            } catch (NumberFormatException ignored) {
            }
        }
        Long finalId = idExact;

        List<Patient> filtered = patients.stream()
                .filter(p -> {
                    if (!q.isEmpty()) {
                        boolean matchId = finalId != null && finalId.equals(p.getIdPatient());
                        boolean matchNom = p.getNom() != null && p.getNom().toLowerCase().contains(q);
                        boolean matchTel = p.getTelephone() != null && p.getTelephone().toLowerCase().contains(q);
                        if (!matchId && !matchNom && !matchTel) {
                            return false;
                        }
                    }
                    if (c.getArchive() != null && p.isArchive() != c.getArchive()) {
                        return false;
                    }
                    if (c.getSexe() != null && p.getSexe() != c.getSexe()) {
                        return false;
                    }
                    if (c.getIdMutuelle() != null) {
                        String m = p.getMutuelle();
                        if (m == null || !m.contains(String.valueOf(c.getIdMutuelle()))) {
                            return false;
                        }
                    }
                    return true;
                })
                .sorted(Comparator.comparing(Patient::getNom, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                        .thenComparing(Patient::getPrenom, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                        .thenComparing(Patient::getIdPatient, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        long total = filtered.size();
        int totalPages = total == 0 ? 1 : (int) Math.ceil((double) total / taille);
        if (page >= totalPages) {
            page = Math.max(0, totalPages - 1);
        }
        int from = page * taille;
        int to = Math.min(filtered.size(), from + taille);
        List<Patient> items = from >= to ? List.of() : filtered.subList(from, to);

        return PageResult.<Patient>builder()
                .items(items)
                .page(page)
                .taillePage(taille)
                .totalElements(total)
                .totalPages(totalPages)
                .build();
    }

    @Override
    public boolean updateMutuelle(Long idPatient, Long idMutuelle) {
        Patient p = findById(idPatient);
        if (p == null) {
            return false;
        }
        p.setMutuelle(idMutuelle == null ? null : "Mutuelle #" + idMutuelle);
        return true;
    }

    @Override
    public boolean archiver(Long idPatient) {
        Patient p = findById(idPatient);
        if (p == null || p.isArchive()) {
            return false;
        }
        p.setArchive(true);
        p.setDateArchivage(LocalDateTime.now());
        return true;
    }

    @Override
    public boolean desarchiver(Long idPatient) {
        Patient p = findById(idPatient);
        if (p == null || !p.isArchive()) {
            return false;
        }
        p.setArchive(false);
        p.setDateArchivage(null);
        return true;
    }
}
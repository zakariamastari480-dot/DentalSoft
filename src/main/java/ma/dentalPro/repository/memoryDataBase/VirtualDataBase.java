package ma.dentalPro.repository.memoryDataBase;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.domain.Sexe;

public class VirtualDataBase {

    public static List<Patient> patients() {

        return new ArrayList<>(
                Arrays.asList(
                        patient(1L, "Fadoua", 20),
                        patient(2L, "Omar", 22),
                        patient(4L, "Souhail", 23),
                        patient(5L, "Amine", 18),
                        patient(6L, "Tarek", 17),
                        patient(7L, "Amina", 20),
                        patient(8L, "Tanae", 30),
                        patient(9L, "Ayman", 26),
                        patient(10L, "Btihal", 27)
                )
        );
    }

    /** Patient de test : la date de naissance est déduite de l'âge d'origine. */
    private static Patient patient(Long id, String nom, int age) {
        return Patient.builder()
                .idPatient(id)
                .nom(nom)
                .prenom("-")
                .dateNaissance(LocalDate.now().minusYears(age))
                .sexe(Sexe.M)
                .build();
    }
}

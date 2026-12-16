package ma.dentalPro.dto.patient.request;

import java.nio.file.Path;
import ma.dentalPro.domain.enums.TypeDocument;

/** Demande d'ajout d'un document ou d'une radio au dossier médical d'un patient. */
public record DocumentAddRequest(
        Long idPatient,
        String titre,
        TypeDocument type,
        Path fichierSource
) { }

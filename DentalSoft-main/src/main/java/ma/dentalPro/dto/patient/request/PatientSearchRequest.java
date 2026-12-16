package ma.dentalPro.dto.patient.request;

import ma.dentalPro.domain.enums.GroupeSanguin;
import ma.dentalPro.domain.enums.Sexe;

/**
 * Critères de la recherche avancée (BF-36). Le texte libre est comparé au nom,
 * au prénom, au téléphone et à l'identifiant (code patient). Les autres champs
 * sont des filtres facultatifs (null = pas de filtre).
 */
public record PatientSearchRequest(
        int page,
        int pageSize,
        String recherche,
        PatientSortField sortField,
        SortDirection direction,
        PatientGroupField groupField,
        PatientStatusFilter statut,
        Sexe sexe,
        GroupeSanguin groupeSanguin
) { }
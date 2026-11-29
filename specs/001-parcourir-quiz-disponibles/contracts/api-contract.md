# API Contract — EXP-01 Parcourir les quiz disponibles

**Date**: 2026-11-29 | Phase 1 | Réf. : `api/sdk/specs/api-docs.json` (à régénérer)

## `GET /api/v1/quizzes/search`

- **Auth** : `permitAll` (anonyme → visibilité GLOBAL uniquement).
- **Query params** : `name`, `visibility` (String), `type` (`USER_REGISTERED|SYSTEM_GENERATED`), `author`, `taxonId`, `createdAfter`, `createdBefore`, `sort` (`NAME|CREATED_AT`, défaut `CREATED_AT`), `direction` (`ASC|DESC`, défaut `DESC`), `page` (0), `size` (20, clamp 1..100), `includeTaxonPreview` (false), `includeTaxon` (false).
- **200** : enveloppe paginée (**corrigé EXP-01**) :
```json
{
  "items": [ { "id": "...", "name": "...", "type": "USER_REGISTERED", "visibility": "GLOBAL",
               "author": "...", "species": [ { "taxonId": 123, "taxon": { "id": 123,
               "scientificName": "Bellis perennis L.", "vernacularName": "Pâquerette",
               "classification": { "family": "Asteraceae", "...": "..." } } } ],
               "createdAt": "...", "updatedAt": "..." } ],
  "page": 0, "size": 20, "totalElements": 42, "totalPages": 3
}
```
- **Visibilité** : `GLOBAL OR author=caller OR (FRIEND AND author IN amisAcceptés)` ; anonyme = GLOBAL.

## `GET /api/v1/feed`

- **Auth** : `permitAll` (anonyme → GLOBAL).
- **Query params** : `page`, `size`, `includeTaxon`, `includeTaxonPreview`.
- **200** : enveloppe paginée (**corrigé EXP-01**) : `{ items: [ { type: "QUIZ", quiz: QuizDtoOut } ], page, size, totalElements, totalPages }`.
- **Comportement** : read-through sur `searchQuizzes(CREATED_AT DESC, page)` — équivalent à la recherche par défaut.

## `GET /api/v1/quizzes/{id}`

- **Auth** : authentifié (pas de contrôle de visibilité — dette connue, hors EXP-01).
- **200** : `QuizDtoOut`.

## Modèles partagés
- `QuizTaxonDtoOut` : `id`, `scientificName`, `classification`, **`vernacularName: String?`** (ajout).
- `MediaDtoOut` : `url`, `type`, `title`, `attributionText`, `licenseType`, `allowsReuse` (attribution obligatoire côté carte).
- `ClassificationDtoOut` : `kingdom, phylum, clazz, order, family, genus` (nullables).

## SDK généré (après régénération)
- `QuizzesApi.searchQuizzes(...): HttpResponse<QuizSearchPageDtoOut>`
- `FeedApi.getFeed(...): HttpResponse<FeedPageDtoOut>`
- Enums : `TypeSearchQuizzes{USER_REGISTERED,SYSTEM_GENERATED}`, `SortSearchQuizzes{NAME,CREATED_AT}`, `DirectionSearchQuizzes{ASC,DESC}` ; `visibility` reste `String`.

## Compatibilité / versionnement
- Changement de contrat = **régénération** de `sdk/specs/api-docs.json` + `sdk/src/.../model/*` via `sdk/scripts/generate.sh` ; pas d'édition manuelle.
- Le mobile peut utiliser `includeBuild("../api/sdk")` en dev ; la validation finale utilise la **version publiée**.

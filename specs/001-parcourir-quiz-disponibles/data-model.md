# Data Model — EXP-01 Parcourir les quiz disponibles

**Date**: 2026-11-29 | Phase 1

## Entités API (existant + ajouts)

### `Quiz` (existant)
| Champ | Type | Notes |
|---|---|---|
| id | String (UUID) | PK |
| name | String | nom du quiz |
| type | `USER_REGISTERED` \| `SYSTEM_GENERATED` | `SYSTEM_GENERATED` = toujours PRIVATE, `author=null` |
| visibility | `GLOBAL` \| `UNLISTED` \| `FRIEND` \| `PRIVATE` | filtre d'autorisation |
| author | String? (UUID) | requis pour `USER_REGISTERED` |
| assignedTo | String? | pour `SYSTEM_GENERATED` |
| species | List<QuizSpecies> | `MIN_SPECIES = 4` appliqué à la lecture |
| createdAt / updatedAt | LocalDateTime | tri par défaut `createdAt DESC` |

### `QuizSpecies` / `QuizTaxonDtoOut` (contrat quiz/feed)
| Champ | Type | Notes |
|---|---|---|
| taxonId | Long | GBIF usage key |
| observationIds | List<Long> | |
| preview | MediaDtoOut? | `includeTaxonPreview=true` |
| taxon | QuizTaxonDtoOut? | `includeTaxon=true` |

### `QuizTaxonDtoOut` (**+ vernacularName**)
| Champ | Type | Notes |
|---|---|---|
| id | Long | |
| scientificName | String | nom complet (`Bellis perennis L.`) |
| classification | ClassificationDtoOut | kingdom…genus |
| **vernacularName** | **String?** | **ajout EXP-01** — FR, repli NQ1 |

### `Taxon` / vernaculaire (**ajout**)
- `Taxon` (existant) : `id`, `scientificName` (full/canonical/authorship), `lineage`, `gbifReference`.
- **`vernacularNames: List<VernacularName>`** (ajout) : `VernacularName(name, language, preferred)`.
- Table **`taxon_vernacular_name`** (nouveau changeSet `taxon-2-vernacular-names`) : `taxon_id BIGINT`, `language VARCHAR(10)`, `name TEXT`, `preferred BOOLEAN`, PK `(taxon_id, language)`, FK CASCADE vers `taxon`.
- Source : GBIF `vernacularNames` (FRA, `preferred` prioritaire).

### Enveloppe de page (**contrat corrigé**)
- `QuizSearchPageDtoOut` : `items: List<QuizDtoOut>`, `page`, `size`, `totalElements: Long`, `totalPages: Int`.
- `FeedPageDtoOut` : `items: List<FeedItemDtoOut>`, idem.
- **Invariant** : `totalPages = if (size == 0) 0 else ceil(totalElements / size)` ; `page`/`size` renvoyés sont les valeurs **clampées** (0.., 1..100).

## Entités mobile (cache Room)

### `QuizEntity` (existant, inchangé)
`id` (PK), `name`, `isFavorite`, `cachedAt`.

### `TaxonEntity` (**+ vernaculaire + métadonnées complètes + LRU**)
| Champ | Type | Notes |
|---|---|---|
| taxonId | Long (PK) | |
| scientificName | String | |
| **vernacularName** | **String?** | **ajout EXP-01** (FR ; repli scientifique à l'affichage) |
| commonName | String? | conservé (compat) — à fusionner avec vernacularName |
| imageUrl | String? | URL de prévisualisation |
| **classification** | **String? (JSON) / colonnes** | **ajout EXP-01** (NQ3=C : toutes les métadonnées taxon) |
| **metadataJson** | **String?** | **ajout EXP-01** — autres métadonnées plante exposées par le contrat |
| cachedAt | Long | epoch ms — **TTL 30 jours enfin lu** |
| **lastAccessedAt** | **Long** | **ajout EXP-01** — pour la **borne LRU configurable** |

> **NQ3=C** : le cache stocke **toutes** les métadonnées taxon utiles (noms, classification, prévisualisation, autres) ; une **borne LRU configurable** limite la taille (éviction des entrées les moins récemment accédées).

### `QuizTaxonCrossRef` (existant)
`quizId`, `taxonId`, PK composite, FK CASCADE. (Pas de `position` aujourd'hui — l'ordre des espèces n'est pas garanti en cache ; hors périmètre EXP-01 mais à noter.)

## Règles de validation / comportement
- Autorisation : `GLOBAL OR author=caller OR (FRIEND AND author IN amisAcceptés)` ; anonyme = GLOBAL.
- `MIN_SPECIES = 4` : un quiz < 4 espèces ne doit pas être seedé (casse la page).
- Cache taxon : si `now - cachedAt < 30 j` → servir sans réseau (serve stale) ; sinon rafraîchir (best-effort, jamais bloquant) ; mise à jour de `lastAccessedAt` à chaque lecture ; **éviction LRU configurable** au-delà de la borne ; purge au logout.
- Repli vernaculaire : **nom scientifique** (NQ1=A).

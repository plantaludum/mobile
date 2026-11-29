# Research — EXP-01 Parcourir les quiz disponibles

**Date**: 2026-11-29 | Phase 0 (résolution des inconnues techniques)

## Décisions

### R1 — Contrat de la liste : enveloppe paginée
- **Décision** : `GET /api/v1/quizzes/search` et `GET /api/v1/feed` exposent une enveloppe `PagedResult<T>` (`items`, `page`, `size`, `totalElements`, `totalPages`). Le runtime la renvoie déjà ; on corrige l'OpenAPI/SDK avec un **wrapper DTO concret** par payload (`QuizSearchPageDtoOut`, `FeedPageDtoOut`) et on régénère le SDK.
- **Rationale** : Springdoc ne peut pas inférer `PagedResult<T>` à travers `ResponseEntity<*>` (générique effacé) ; un wrapper concret rend `doc == wire` par construction.
- **Alternatives** : (a) `@Schema(implementation = PagedResult::class)` → type variable `T` non résolu ; (b) garder le DTO nu → SDK incapable de désérialiser l'enveloppe (bug actuel).

### R2 — Source du nom vernaculaire
- **Décision** : le vernaculaire (FR) est ingéré depuis GBIF `species.species.getNameUsageVernacularNames(usageKey)` (SDK GBIF 0.1.2 déjà présent), filtré `language == FRA`, `preferred` prioritaire, stocké dans `taxon_vernacular_name`, exposé dans `TaxonDtoOut` puis `QuizTaxonDtoOut`. Le mobile ne tape **pas** GBIF en direct.
- **Rationale** : évite les appels GBIF répétés côté mobile (exigence utilisateur) ; respecte la frontière API de la constitution ; le SDK GBIF fournit déjà l'endpoint.
- **Alternatives** : saisie manuelle seule (ne couvre pas le catalogue) ; GBIF direct depuis le mobile (interdit + surcharge).

### R3 — Repli quand le vernaculaire FR manque
- **Décision provisoire** : repli = nom scientifique (déjà proposé par le plan d'adoption).
- **Statut** : **NQ1** ouvert (produit). Le plan prévoit un repli configurable pour ne pas dépendre de la réponse.

### R4 — Cache local robuste des métadonnées taxon
- **Décision** : cache Room des métadonnées taxon (nom scientifique, vernaculaire, + métadonnées utiles selon NQ3) avec **TTL long**, réseau d'abord, **serve stale** en repli, rafraîchissement à l'usage en cas d'absence/péremption, purge au logout. Le cache quiz (feed) reste un cache de remplacement court ; le cache taxon est le cache « long ».
- **Rationale** : données stables ; minimiser les appels GBIF/Plantaludum (exigence utilisateur) ; Room déjà en place.
- **Statut** : **NQ2** (durée/invalidation) et **NQ3** (périmètre/borne) ouverts (produit).
- **Alternatives** : refetch systématique (contredit l'exigence) ; offline-first complet (hors MVP).

### R5 — Pagination UI
- **Décision** : défilement infini (Q1=A), `OnLoadMore` jusqu'à `page == totalPages`, arrêt propre, erreur de page non bloquante.
- **Alternatives** : bouton « Charger plus » (rejeté par l'utilisateur) ; page fixe (rejeté).

### R6 — Contenu jour 1 anonyme
- **Décision** : seeder `EditorialQuizzesSeeder` (PROD) de quiz `GLOBAL` `USER_REGISTERED` (auteur UUID fixe, ≥4 espèces), car `SystemGeneratedQuiz` est toujours `PRIVATE` et invisible.
- **Rationale** : rendre Explore non vide pour un visiteur (Q3=A) sans changer l'authz.

### R7 — Ordre par défaut
- **Décision** : `CREATED_AT DESC` + clé secondaire `id ASC` (déjà en place côté API) ; cohérent avec le feed.
- **Alternatives** : `NAME ASC` (stable mais moins « découverte »).

## Points de vigilance (faits)
- `MIN_SPECIES = 4` est appliqué **à la lecture** : un quiz seedé invalide casse toute la page `search`/`feed`.
- `QuizTaxonDtoOut` vit dans `quiz-api`, pas `taxon-api`.
- `TaxonDtoOut.scientificName` porte le nom **complet** (`Bellis perennis L.`), pas le canonique — impact libellé carte.
- La constitution API ligne 43 est factuellement fausse sur la pagination → flow-back.

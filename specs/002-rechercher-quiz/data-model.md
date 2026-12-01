# Data Model — EXP-02A Rechercher un quiz

**Date**: 2026-12-01 | Phase 1

## Aucune migration de données mobile

EXP-02A n'ajoute **aucune entité Room** et **aucune migration de base locale** : la recherche est réseau uniquement (Q5=A), elle ne lit ni n'écrit le cache du feed ; le cache taxon existant (TTL 30 j, EXP-01) est seulement **lu** pour la cohérence des cartes. La version de `PlantaludumDatabase` ne bouge pas.

## Entités de présentation (nouvelles, en mémoire)

### `SearchState`
| Champ | Type | Notes |
|---|---|---|
| query | String | texte brut saisi (affiché tel quel dans la barre) |
| term | String? | terme normalisé (trim) si ≥ 2 caractères, sinon `null` → aucune requête |
| quizzes | List\<Quiz\> | résultats affichés, dédupliqués par `id` |
| isLoading / isLoadingMore | Boolean | première page / page suivante |
| error | SearchError? | erreur première page (`NO_INTERNET`, `TIMEOUT`, `SERVER`, `UNKNOWN`) |
| loadMoreError | Boolean | échec non bloquant de page suivante |
| hasLoaded | Boolean | distinguer « pas encore cherché » de « recherche vide » |
| page / totalPages | Int | pagination serveur |
| endReached | Boolean | arrêt propre du défilement |
| invitation / tooShort | Boolean (dérivés) | état initial vs saisie < 2 caractères vs aucun résultat |

### `SearchAction`
| Action | Notes |
|---|---|
| OnQueryChange(String) | met à jour `query`, programme le debounce 300 ms |
| OnRetry | relance la recherche courante (première page ou page suivante selon le contexte) |
| OnLoadMore | page suivante en défilement infini |

### `SearchError`
Enum miroir de `FeedError` : `NO_INTERNET`, `TIMEOUT`, `SERVER`, `UNKNOWN` (mapping depuis `DataError.Remote`).

## Entités de domaine (extension, pas de nouveau type)

### `QuizRepository` (+ 1 méthode)
```kotlin
suspend fun searchQuizzes(
    name: String,
    page: Int = 0,
    size: Int = DEFAULT_PAGE_SIZE,
): Result<QuizPage, DataError.Remote>
```
- Réseau uniquement ; **aucune** lecture/écriture du cache du feed (contrairement à `getQuizzes`, qui remplace le cache en page 0 et sert le cache en repli).
- Le cache **taxon** reste lisible via la résolution existante (`resolveTaxons`) pour les métadonnées des cartes ; aucune écriture n'y est faite par la recherche (`replaceFeed` n'est jamais appelé).
- Échec réseau → `Result.Error` (pas de repli cache).

### `QuizRemoteDataSource` / `PlantaludumQuizRemoteDataSource`
```kotlin
suspend fun searchQuizzes(page: Int, size: Int, name: String? = null): Result<QuizPageDto, DataError.Remote>
```
- Passe `name` au SDK `QuizzesApi.searchQuizzes(name = …, page, size, includeTaxon = true, includeTaxonPreview = true)` — le paramètre existe déjà dans le SDK 0.2.0.

## Entités API (aucun changement de contrat)

### `Quiz` / `quiz.name` (existant)
| Champ | Type | Notes |
|---|---|---|
| name | TEXT | filtré par `name` (sous-chaîne, casse ignorée) ; index trigram côté serveur (tranche API) |

### Tranche `api` (optimisation, **sans contrat**)
| Objet | Nature | Notes |
|---|---|---|
| `pg_trgm` | extension PostgreSQL (changeSet `quiz-3`) | `CREATE EXTENSION IF NOT EXISTS` ; rollback documenté |
| `idx_quiz_name_trgm` | index GIN sur `lower(name) gin_trgm_ops` (changeSet `quiz-4`) | expression alignée au prédicat émis (`LOWER(name) LIKE LOWER(?)`) — **vérifiée** à l'implémentation ; rollback `DROP INDEX` avant l'extension |
| Échappement `LIKE` | code adapter uniquement | `\` → `\\`, `%` → `\%`, `_` → `\_` ; sémantique sous-chaîne inchangée |

Aucune table, colonne ou ligne de données n'est créée/modifiée par EXP-02A ; l'OpenAPI (`sdk/specs/api-docs.json`) et le SDK 0.2.0 restent inchangés.

## Modèle de flux (résumé)

```text
Barre de recherche ──(debounce 300 ms, ≥ 2 car.)──▶ SearchViewModel
   │ annule le job précédent au changement de terme
   ▼
QuizRepository.searchQuizzes(name, page, size) ──▶ SDK 0.2.0 (paramètre `name` existant, aucune republication)
   │ réseau uniquement ; cache feed jamais touché ; cache taxon lu pour les cartes
   ▼
QuizPage(quizzes, page, totalPages) ──▶ SearchState ──▶ LazyColumn + QuizCard (EXP-01)
   │ fin de liste (endReached) : arrêt propre ; erreur de page : pied « Réessayer »
```

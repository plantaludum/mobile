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

## Entités de domaine (feed d'un côté, recherche de l'autre — correctifs post-revue)

### `QuizRepository` (feed — **redevient feed-only**)
```kotlin
suspend fun getQuizzes(page: Int = 0, size: Int = DEFAULT_PAGE_SIZE): Result<QuizPage, DataError.Remote>
```
- La méthode `searchQuizzes` **disparaît** de cette interface (correctif post-revue item 3) : le feed ne porte plus de chemin de recherche.
- `getQuizzes` bascule son appel remote vers l'endpoint **feed dédié** (item 2) ; la logique de cache (accumulation page 0+, TTL, repli hors ligne) est inchangée.

### `SearchQuizRepository` (nouveau, `features/search/domain`)
```kotlin
suspend fun searchQuizzes(
    name: String,
    page: Int = 0,
    size: Int = DEFAULT_PAGE_SIZE,
): Result<QuizPage, DataError.Remote>
```
- Réseau uniquement ; **aucune** lecture/écriture du cache du feed (contrairement à `getQuizzes`, qui remplace le cache en page 0 et sert le cache en repli).
- Les métadonnées taxon des cartes passent par le **résolveur partagé** (`TaxonMetadataResolver`, extrait de l'ancien `resolveTaxons` : cache taxon en lecture + payload, règle TTL/stale unique pour les deux repositories).
- Échec réseau → `Result.Error` (pas de repli cache). Implémentation : `DefaultSearchQuizRepository` (`features/search/data/repository`).

### `QuizRemoteDataSource` / `PlantaludumQuizRemoteDataSource` (feed — feed-only)
```kotlin
suspend fun getFeed(page: Int, size: Int): Result<QuizPageDto, DataError.Remote>
```
- Appelle `apiClient.feed.getFeed(page, size, includeTaxon = true, includeTaxonPreview = true)` (SDK 0.2.0) et mappe `FeedPageDtoOut` → `QuizPageDto` : `items = envelope.items.mapNotNull { it.quiz }` (le feed v1 n'émet que des items `QUIZ` ; un éventuel item non-quiz est ignoré, comportement documenté), `totalElements`/`totalPages` relayés tels quels.

### `SearchQuizRemoteDataSource` (nouveau, `features/search/data/network`)
```kotlin
suspend fun searchQuizzes(page: Int, size: Int, name: String?): Result<QuizPageDto, DataError.Remote>
```
- Appelle `apiClient.quizzes.searchQuizzes(name = …, page, size, includeTaxon = true, includeTaxonPreview = true)` — le paramètre existe déjà dans le SDK 0.2.0.

### `TaxonMetadataResolver` (nouveau, partagé)
- Extrait de l'ancien `resolveTaxons` de `DefaultQuizRepository` : entrée cache taxon + payload de la page, sortie métadonnées fusionnées (entrée fraîche servie telle quelle, entrée périmée remplacée par le payload, sinon servie stale). Une seule définition de la règle, utilisée par le feed **et** la recherche.

## Entités API (aucun changement de contrat)

### `Quiz` / `quiz.name` (existant)
| Champ | Type | Notes |
|---|---|---|
| name | TEXT | filtré par `name` (sous-chaîne, casse ignorée) ; index trigram côté serveur (tranche API) |

### Tranche `api` (optimisation, **sans contrat** — état implémenté + correctifs T100+)
| Objet | Nature | Notes |
|---|---|---|
| `pg_trgm` | extension PostgreSQL (changeSet `quiz-3`, **exécuté en dev**) | `CREATE EXTENSION IF NOT EXISTS` ; rollback documenté |
| `idx_quiz_name_trgm` | index GIN sur `upper(name) gin_trgm_ops` (changeSet `quiz-4`, **exécuté en dev**) | prédicat tracé : `UPPER("quiz"."name") LIKE UPPER(?)` (pas `LOWER` comme supposé au plan initial) ; rollback `DROP INDEX` avant l'extension |
| Échappement `LIKE` | code adapter (**implémenté**) | `\` → `\\`, `%` → `\%`, `_` → `\_` ; sémantique sous-chaîne inchangée |
| `unaccent` | extension PostgreSQL (changeSet **`quiz-5`**, correctif post-revue) | `CREATE EXTENSION IF NOT EXISTS` ; extension de confiance ; même repli prod que `pg_trgm` |
| `plantaludum_unaccent(text)` | fonction wrapper **IMMUTABLE** (changeSet **`quiz-6`**) | `unaccent` est STABLE (non indexable tel quel) → wrapper avec dictionnaire qualifié + `search_path` épinglé ; dictionnaire **gelé** après création de l'index |
| Index réaligné | `idx_quiz_name_trgm` sur `plantaludum_unaccent(upper(name)) gin_trgm_ops` (changeSet **`quiz-7`**) | drop + recréation (le prédicat passe en pré-requête SQL brute) ; rollback qui **restaure `upper(name)`** ; jamais `CASCADE` |
| Prédicat `name` | pré-requête SQL brute (correctif) | `WHERE plantaludum_unaccent(upper(name)) LIKE '%' || plantaludum_unaccent(upper(:pattern)) || '%'` avec `escapeLike` conservé ; terme désaccentué **du même côté que la colonne** |

Aucune table, colonne ou ligne de données n'est créée/modifiée par EXP-02A ; l'OpenAPI (`sdk/specs/api-docs.json`) et le SDK 0.2.0 restent inchangés. **`quiz-3`/`quiz-4` ne sont plus modifiables** (exécutés) : les correctifs passent par de nouveaux changeSets `quiz-5+`.

## Modèle de flux (résumé, après correctifs post-revue)

```text
── Feed (Explorer) ──────────────────────────────────────────────
FeedViewModel ──▶ QuizRepository.getQuizzes(page, size)
   └─▶ QuizRemoteDataSource.getFeed(page, size) ──▶ SDK 0.2.0 : FeedApi.getFeed (GET /api/v1/feed)
         │ cache Room : accumulation page 0+, TTL 30 j, repli hors ligne (EXP-01 inchangé)
         ▼
      QuizPage ──▶ FeedState ──▶ LazyColumn + QuizCard

── Recherche (module search) ───────────────────────────────────
SearchViewModel ──(debounce 300 ms, ≥ 2 car., requestToken)──▶
   └─▶ SearchQuizRepository.searchQuizzes(name, page, size)
         └─▶ SearchQuizRemoteDataSource ──▶ SDK 0.2.0 : QuizzesApi.searchQuizzes(name=…) (GET /api/v1/quizzes/search)
               │ réseau uniquement ; cache feed jamais touché ; métadonnées taxon via TaxonMetadataResolver (partagé)
               ▼
            QuizPage ──▶ SearchState ──▶ LazyColumn + QuizCard (réutilisé)
               │ fin de liste (endReached) : arrêt propre ; erreur de page : pied « Réessayer »
```

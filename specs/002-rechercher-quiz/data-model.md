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
| name | TEXT | filtré par `name` — **recherche par mots** après le remplacement FTS (2026-12-02 : ET + préfixes, casse et accents ignorés, config `simple`) ; vecteur généré `name_search` + index GIN côté serveur (tranche API) |

### Tranche `api` (optimisation, **sans contrat** — round 1 implémenté, **remplacement FTS 2026-12-02 en plan T140+**)
| Objet | Nature | Notes |
|---|---|---|
| `pg_trgm` | extension PostgreSQL (**round 1, exécuté en dev**) | **Supersédée** : `pg_trgm` **quitte le changelog reconsolidé** (décision user 2026-12-02 — tolérance aux fautes refusée) ; rollback de la réconciliation dev le retire |
| `idx_quiz_name_trgm` | index GIN trigram (**round 1, exécuté en dev**) | **Supersédé** : remplacé par l'index GIN sur la colonne générée ; absent après réconciliation |
| `unaccent` | extension PostgreSQL (changeSet reconsolidé **`quiz-3-unaccent-extension`**) | **Conservée** (décision user : V12 acquis — « pres » doit toujours trouver « prés ») ; extension de confiance ; repli = fonction identité si refusée |
| `plantaludum_unaccent(text)` | fonction wrapper **IMMUTABLE** (changeSet **`quiz-4-quiz-name-unaccent-function`**, inchangé) | dictionnaire qualifié, `search_path` épinglé ; dictionnaire **gelé** ; la seule définition de « désaccentué », utilisée par la colonne générée **et** par la tokenisation du terme |
| `name_search` | **colonne `tsvector` générée STOCKÉE** (changeSet **`quiz-5-quiz-name-search-fts`**) | `GENERATED ALWAYS AS (to_tsvector('simple', plantaludum_unaccent(name))) STORED` — toujours synchronisée avec `name` ; plus de `upper()` (le FTS normalise la casse) ; réécriture de table à la migration |
| `idx_quiz_name_search` | index **GIN** sur `name_search` (même changeSet) | sert le prédicat `@@` et le tri par pertinence ; rollback index puis colonne |
| Prédicat `name` | **branche SQL native** quand `name` est présent | `tsquery` construite en SQL (tokenisation `[[:alnum:]]+` sur `lower(plantaludum_unaccent(:term))`, `string_agg(token ‖ ':*', ' & ')`, `to_tsquery('simple', :q)`) ; `COUNT` + page `LIMIT/OFFSET` ordonnée `ts_rank DESC, created_at DESC, id ASC` ; entités rechargées par ids de page ; `escapeLike` **disparaît** (jokers inert) |
| Ordre | pertinence sans `sort`, départage récence ; tri explicite honoré depuis EXP-02B (041) | `sort` absent + `name` ⇒ pertinence ; `sort` explicite ⇒ `<critère> <dir>, created_at <dir>, id ASC` ; chemin sans `name` (feed) inchangé |

Aucune ligne de données n'est modifiée par EXP-02A (la colonne générée est **calculée par le moteur** — réécriture de table à l'application, pas de migration de données) ; l'OpenAPI (`sdk/specs/api-docs.json`) et le SDK 0.2.0 restent inchangés. La **reconsolidation** du changelog (revert des `quiz-3..5` actuels puis nouvelle version) est autorisée par l'utilisateur sur cette branche non mergée ; la base dev est réconciliée par rollback puis update.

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

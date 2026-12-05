# Data Model — EXP-02B Filtrer et trier les quiz (mobile)

**Date**: 2026-12-02 | Phase `speckit-plan`, amendée en phase `speckit-tasks` (décision lead M14 — `authorId` résolu par le ViewModel) | **Statut : Approved** (décisions Q1..Q9 et défauts D1..D17 de `research.md` §0). Noms de types = décision de plan (contestables, cf. `plan.md` §Choix contestables).

> **Révisions PLANT-47** : les champs `filters`/`isFilterSheetOpen`/`canFilterMine`/`isFiltered` de `FeedState`, le `FilteredQuizRepository` et la feuille Explorer décrits ci-dessous **sont retirés**. Explorer est le feed EXP-01 sans contrôles ; Rechercher porte seule les filtres/tri. **Round 2 (2026-12-05)** : `SearchState.draftFilters` est retiré, chaque choix s'applique **en temps réel**, et la feuille se termine par un unique bouton outline « Réinitialiser », toujours visible.

## Aucune migration locale

Aucune entité Room, aucune migration, `PlantaludumDatabase` inchangée. Les vues filtrées sont **réseau uniquement** (Q3/D7) : le cache du feed (accumulation page 0+, TTL 30 j, repli hors ligne — EXP-01) n'est ni lu ni écrit ; le cache de métadonnées taxon reste lisible (lecture seule, motif `TaxonMetadataResolver`).

## Modèle de filtres (nouveau — `features/explore/domain`, partagé avec `features/search` qui dépend déjà d'`explore`)

### `QuizOrigin`
| Valeur | Libellé FR / EN | Paramètres SDK 0.3.0 | Disponibilité |
|---|---|---|---|
| `ALL` (défaut) | Tous / All | aucun | toujours |
| `OFFICIAL` | Officiels / Official | `type = EDITORIAL` | toujours |
| `COMMUNITY` | Communautaires / Community | `type = USER_REGISTERED` | toujours |
| `MINE` | Mes quiz / My quizzes | `type = USER_REGISTERED`, `author = <UserProfile.subject>` | **connecté avec `subject` non nul** (D10) |

Choix unique (groupe radio) ; `MINE` exclusif des autres par construction.

### `QuizSort`
| Valeur | Libellé FR / EN | Paramètres SDK 0.3.0 | Explorer | Rechercher |
|---|---|---|---|---|
| `NEWEST` | Plus récents / Newest | `sort = CREATED_AT, direction = DESC` | **défaut** | option |
| `RELEVANCE` | Pertinence / Relevance | `sort` **absent** (pertinence serveur quand `name` est présent) | — | **défaut** |
| `POPULAR` | Populaires / Popular | `sort = POPULARITY, direction = DESC` | option | option |
| `PLANT_COUNT` | Nombre de plantes / Plant count | `sort = PLANT_COUNT, direction = DESC` | option | option |

Aucun contrôle de direction ; « Plus anciens » / « A–Z » non modélisés (Q1).

### `QuizFilters`
```kotlin
data class QuizFilters(val origin: QuizOrigin, val sort: QuizSort) {
    companion object {
        val ExploreDefault = QuizFilters(QuizOrigin.ALL, QuizSort.NEWEST)
        val SearchDefault = QuizFilters(QuizOrigin.ALL, QuizSort.RELEVANCE)
    }
}
```
- `activeCount(default)` = (`origin != ALL`) + (`sort != default.sort`) → valeur de la pastille (FR-006) ; `isActive = activeCount > 0`.
- `ExploreDefault` ⇒ chemin **feed** (EXP-01 intact) ; toute autre valeur ⇒ chemin **filtré** (`/quizzes/search`).

## Couche data

### `QuizSearchRemoteDataSource` (généralisation de `SearchQuizRemoteDataSource`, `features/explore/data/network` — contestable C-M2)
```kotlin
suspend fun searchQuizzes(
    name: String?,              // null sur Explorer, terme sur Rechercher
    filters: QuizFilters,
    authorId: String?,          // fourni par le ViewModel (ProfileSource) pour MINE — jamais résolu par le repository (décision lead 2026-12-02, M14)
    page: Int,
    size: Int,
): Result<QuizPageDto, DataError.Remote>
```
- Appelle `apiClient.quizzes.searchQuizzes(name, type, author, sort, direction, page, size, includeTaxonPreview = true, includeTaxon = true)` ; mapping `QuizSearchPageDtoOut → QuizPageDto` inchangé (motif `PlantaludumSearchQuizRemoteDataSource`).
- `RELEVANCE` ⇒ **n'envoie pas** `sort` (SDK 0.3.0 : `sort` sans défaut). Un test `MockEngine` fige la chaîne de requête de chaque combinaison (absence de `sort` en pertinence, `type`/`author` pour chaque origine).
- KDoc corrigée : « recherche par mots (FTS) », plus « substring ».

### Repositories
| Repository | Changement |
|---|---|
| `QuizRepository` / `DefaultQuizRepository` (feed) | **inchangé** — vue par défaut d'Explorer, cache EXP-01 |
| `FilteredQuizRepository` / `DefaultFilteredQuizRepository` (nouveau, `features/explore`) | `getQuizzes(filters, authorId, page, size)` → data source sans `name` ; réseau uniquement ; métadonnées taxon via `TaxonMetadataResolver` (lecture seule) ; test `FilteredQuizRepositoryNoCacheTest` (miroir de `SearchRepositoryNoCacheTest`) |
| `SearchQuizRepository` / `DefaultSearchQuizRepository` | signature étendue : `searchQuizzes(term, filters, authorId, page, size)` ; défaut `SearchDefault` ⇒ requête identique à EXP-02A hors `sort` (plus envoyé) |

**Résolution de `authorId`** (décision lead 2026-12-02 — M14, alignée sur le code vérifié) : le **ViewModel** lit `ProfileSource` (`UserProfile.subject`, nullable) et **passe `authorId` en paramètre** au repository / data source ; aucun repository n'injecte `ProfileSource` (motif existant : `FeedViewModel` observe déjà `ProfileSource`, `SessionRepository` l'implémente, aucun repository ne le consomme). `MINE` sans `subject` non nul est impossible côté ViewModel (retour à `ALL`, D10).

## Couche présentation

### `FeedState` (étendu)
| Champ ajouté | Type | Notes |
|---|---|---|
| `filters` | `QuizFilters` | défaut `ExploreDefault` |
| `isFilterSheetOpen` | `Boolean` | |
| `canFilterMine` | `Boolean` (dérivé du profil) | `profile?.subject != null` |
| `isFiltered` (dérivé) | `Boolean` | `filters != ExploreDefault` → choisit le message d'état vide (FR-011) et l'action hors ligne (FR-010) |

`isFromCache` n'est vrai qu'en vue par défaut. `FeedError` inchangé (le libellé « Voir tous les quiz » est une action d'écran, pas une erreur).

### `FeedAction` (ajouts)
`OnOpenFilters`, `OnDismissFilters`, `OnOriginChange(QuizOrigin)`, `OnSortChange(QuizSort)`, `OnResetFilters`, `OnShowAllQuizzes` (= reset, déclenché depuis l'erreur hors ligne filtrée).

### `FeedViewModel` (D12)
- Ajoute `requestToken` + annulation du job en vol à chaque changement de filtre/tri/reset (remplace la garde `if (loadJob?.isActive == true) return` pour ces chemins ; `OnRetry`/`OnLoadMore` gardent leur garde).
- Changement ⇒ `scrollToTopEvents` (canal/`SharedFlow` d'événement one-shot) + page 0 ; la liste courante reste affichée avec un indicateur de rechargement jusqu'à la réponse (pas de flash blanc).
- Observe le profil : si `origin == MINE` et le profil devient nul ⇒ origine `ALL` + rechargement.

### `SearchState` / `SearchAction` / `SearchViewModel`
- `SearchState.filters: QuizFilters` (défaut `SearchDefault`), `isFilterSheetOpen`, `canFilterMine`.
- Actions : `OnOpenFilters`, `OnDismissFilters`, `OnOriginChange`, `OnSortChange`, `OnResetFilters`.
- Changement de filtre/tri avec terme valide ⇒ annule debounce + requête, `searchFirstPage(term)` immédiat ; terme < 2 ⇒ état mémorisé, aucune requête (D9).
- `SearchViewModel` reçoit `ProfileSource` (nouvelle dépendance DI) pour « Mes quiz ».

### Composants UI partagés (nouveaux, `core/presentation` ou `features/explore/presentation/filters`)
- `QuizFilterSheet(filters, availableSorts, canFilterMine, onOriginChange, onSortChange, onReset, onDismiss)` — `ModalBottomSheet` M3, deux sections (« Origine », « Trier par ») en choix unique, « Réinitialiser » si actif.
- `QuizFilterButton(activeCount, currentSortLabel, onClick)` — `BadgedBox` + `Lucide.Filter` ; content description « Filtres et tri : <tri>, <n> actifs ».
- `QuizFilterResetAction(onClick)` — `TextButton` « Réinitialiser » affiché seulement si actif.

## Flux

```text
── Explorer, ExploreDefault (inchangé EXP-01) ────────────────────────────
FeedViewModel ─▶ QuizRepository.getQuizzes ─▶ GET /api/v1/feed  (cache Room, repli hors ligne)

── Explorer, filtres ≠ défaut (réseau uniquement) ─────────────────────────
FeedViewModel(token) ─▶ FilteredQuizRepository.getQuizzes(filters, authorId)
   └─▶ QuizSearchRemoteDataSource(name = null) ─▶ GET /api/v1/quizzes/search?type=…&author=…&sort=…&direction=DESC
         hors ligne ⇒ erreur + « Réessayer » + « Voir tous les quiz » (⇒ ExploreDefault ⇒ feed/cache)

── Rechercher ──────────────────────────────────────────────────────────────
SearchViewModel(debounce 300 ms à la frappe ; immédiat sur filtre) ─▶ SearchQuizRepository.searchQuizzes(term, filters, authorId)
   └─▶ QuizSearchRemoteDataSource(name = term) ─▶ GET /api/v1/quizzes/search?name=…[&type][&author][&sort&direction]
         RELEVANCE ⇒ sans sort ⇒ ts_rank serveur (EXP-02A)
```

# Implementation Plan: EXP-02B — Filtrer et trier les quiz (mobile)

**Branch**: `feat/exp-02b-filtrer-trier-quiz` (à créer en implement) | **Date**: 2026-12-02 (amendé en phase `speckit-tasks` — **décisions lead 2026-12-02** : M1, M3/M8, M5, M6, M13 ; C-M1..C-M6 adoptés, voir §Choix contestables), **puis raffiné sur l'analyze (round 2, 2026-12-02 — écarts `analysis.md` M1–M6)** : « publié » = tag `sdk-v0.3.0` via l'`includeBuild` existant (M1-b) ; reset `isLoadingMore`/`loadMoreError` + échec de rechargement ⇒ liste vidée + `ErrorState` (M2/M3) ; `canFilterMine = profile?.subject != null` (M4) ; signatures de fakes neutres d'assertion (M5) ; `MessageState`/`ErrorState` + slot d'action (M6) | **Spec**: [spec.md](./spec.md) | **Data model**: [data-model.md](./data-model.md) | **Contrat**: [contracts/api-contract.md](./contracts/api-contract.md) | **Tranche API**: `api/specs/EXP-02B-filtrer-trier-quiz/plan.md`

## Summary

Explorer et Rechercher gagnent une **icône filtre** ouvrant une **bottom sheet M3** (origine : Tous / Officiels / Communautaires / Mes quiz ; tri : Plus récents / Pertinence (Rechercher) / Populaires / Nombre de plantes). Hors de la feuille, une **pastille** sur l'icône et une action **« Réinitialiser »** (un tap) signalent et annulent les choix actifs. La vue par défaut d'Explorer reste le feed EXP-01 (cache intact) ; toute autre combinaison passe par `GET /api/v1/quizzes/search`, réseau uniquement, avec « Voir tous les quiz » hors ligne. `FeedViewModel` adopte le jeton d'obsolescence de `SearchViewModel`. Dépend du **SDK 0.3.0** publié (montée coordonnée — le SDK 0.2.0 ne lit plus les quiz `EDITORIAL`).

## Technical Context

**Language/Version**: Kotlin Multiplatform, Compose Multiplatform (Material 3), Koin, Ktor, Room (inchangé).
**Primary Dependencies**: `plantaludum-api-kotlin-sdk` **0.2.0 → 0.3.0** (`gradle/libs.versions.toml:20`) ; dev local via `includeBuild("../api/sdk")` ; icônes `com.composables.icons.lucide` (`Filter` déjà importé).
**Storage**: aucune nouvelle persistance ; état des filtres en mémoire du ViewModel (survit au changement d'onglet via `saveState`/`restoreState`, `AppNavigationBar.kt:20-22`).
**Testing**: `commonTest` (`FeedViewModelTest`, `SearchViewModelTest`, `SearchRemoteDataSourceTest`, `SearchRepositoryNoCacheTest`, `FeedRemoteDataSourceTest`, `QuizCacheTest`), Ktor `MockEngine`, `kotlinx-coroutines-test`.
**Constraints**: ne pas toucher `shared/build.gradle.kts` (modification locale de l'utilisateur) ; i18n `values`/`values-en`/`values-fr` ; non-régression EXP-01/EXP-02A sans modification d'assertion.

## Constitution Check

| Gate | Statut |
|---|---|
| Chaîne Spec Kit | PASS — clarify tranchée ; plan écrit ; tasks à suivre |
| Périmètre MVP (cache consultation seul, pas de mode hors ligne complet) | PASS — vues filtrées réseau uniquement, cache EXP-01 intact |
| SDK généré consommé via la couche data ; version publiée déclarée | PASS — 0.3.0 déclarée ; **validation finale sur le tag `sdk-v0.3.0` via l'`includeBuild` existant** (« publié », décision lead M1-b 2026-12-02) ; l'artifact packages GitHub sert aux consommateurs hors includeBuild ; dette « includeBuild conditionnel + dépôt Maven » consignée hors périmètre (§Choix contestables) |
| i18n synchronisée sur 3 dossiers | PASS — §i18n |
| États d'écran (loading, vide, erreur, retry, partiel/cache, accessibilité) | PASS — vide filtré, hors ligne filtré, rechargement sans flash, content descriptions |
| Figma `0:1` | PASS — `522:8880` (icône filtre), `23:1327` (bottom sheet) ; Explorer `469:4488` sans contrôle → icône ajoutée dans la barre (écart assumé, Q5) |
| Gates mobiles | PASS — §Gates |

## Project Structure

```text
specs/003-filtrer-trier-quiz/
├── spec.md, research.md, data-model.md, contracts/api-contract.md, checklists/requirements.md   # Approved (+ correctifs lead 2026-12-02)
├── plan.md        # ce fichier
├── tasks.md       # écrit (phase tasks 2026-12-02, T180–T196)
└── quickstart.md  # écrit (phase tasks 2026-12-02, V1–V14)

shared/src/commonMain/kotlin/org/plantaludum/mobileapp/
├── features/explore/domain/QuizFilters.kt                       # NOUVEAU : QuizOrigin, QuizSort, QuizFilters
├── features/explore/domain/FilteredQuizRepository.kt            # NOUVEAU
├── features/explore/data/network/QuizSearchRemoteDataSource.kt  # NOUVEAU (généralise SearchQuizRemoteDataSource)
├── features/explore/data/repository/DefaultFilteredQuizRepository.kt  # NOUVEAU
├── features/explore/presentation/filters/QuizFilterSheet.kt     # NOUVEAU (ModalBottomSheet)
├── features/explore/presentation/filters/QuizFilterButton.kt    # NOUVEAU (BadgedBox + Lucide.Filter)
├── features/explore/presentation/feed/{FeedState,FeedAction,FeedViewModel,FeedScreen}.kt  # modifiés
├── features/explore/di/ExploreModule.kt                         # + data source, repository
├── features/search/data/network/SearchQuizRemoteDataSource.kt   # supprimé → remplacé (ou délègue — C-M2)
├── features/search/{domain/SearchQuizRepository, data/repository/DefaultSearchQuizRepository}.kt  # signature filters
├── features/search/presentation/search/{SearchState,SearchAction,SearchViewModel,SearchScreen}.kt  # modifiés
└── features/search/di/SearchModule.kt                           # ProfileSource injecté
shared/src/commonMain/composeResources/values{,-en,-fr}/strings.xml
gradle/libs.versions.toml                                        # plantaludum-apiSdk = "0.3.0"
```

## Design

### A. Domaine / data
1. `QuizFilters` (data-model) : `QuizOrigin { ALL, OFFICIAL, COMMUNITY, MINE }`, `QuizSort { NEWEST, RELEVANCE, POPULAR, PLANT_COUNT }`, défauts par onglet, `activeCount(default)`.
2. `QuizSearchRemoteDataSource.searchQuizzes(name?, filters, authorId?, page, size)` → `apiClient.quizzes.searchQuizzes(...)` : mapping origine → `type`/`author`, tri → `sort`/`direction` (**`RELEVANCE` ⇒ `sort = null`**), `includeTaxon = includeTaxonPreview = true`. KDoc FTS (corrige la dérive « substring »).
3. `DefaultFilteredQuizRepository` : réseau uniquement ; `TaxonMetadataResolver` en lecture ; aucune référence à `QuizLocalDataSource`.
4. `DefaultSearchQuizRepository` : passe `filters`/`authorId` ; inchangé sinon.
5. `authorId` résolu par le ViewModel depuis `ProfileSource` (`UserProfile.subject`) — `MINE` impossible sans `subject`.

### B. `FeedViewModel` (D8, D12)
- `requestToken` ; `reloadFirstPage(reason)` : annule `loadJob`, `++token`, **garde la liste courante à l'écran** — pas de champ `isRefreshing` (absent du `FeedState` réel : `isLoading`/`isLoadingMore` ; liste non vide ⇒ elle reste affichée pendant le rechargement, indicateur discret non bloquant ; liste vide ⇒ `isLoading = true`) *(décision lead 2026-12-02 — M13)*, **remet `isLoadingMore = false` et `loadMoreError = false`** (annulation d'un `loadNextPage` en vol : sinon la garde bloque la pagination de la nouvelle vue) *(raffinement analyze — M2, lead 2026-12-02)*, **et sur échec : vide la liste puis `error`** — jamais l'ancienne liste sous le nouveau filtre *(raffinement analyze — M3, lead 2026-12-02)*, émet `scrollToTop`, appelle feed si `ExploreDefault`, sinon `FilteredQuizRepository` ; réponse avec jeton périmé ignorée ; `loadNextPage` capture le jeton et le chemin courant.
- `OnRetry`/`OnLoadMore` conservent leur sémantique ; la garde `if (loadJob?.isActive == true) return` reste pour `OnRetry` seul.
- Erreur en vue filtrée : `error` + `isFiltered` ⇒ l'écran ajoute « Voir tous les quiz » (`OnShowAllQuizzes` = reset).
- Profil : `MINE` actif et **`subject` passant non-nul → nul** ⇒ `ALL` + rechargement (uniquement sur cette transition, pas à chaque émission) ; `canFilterMine = profile?.subject != null` (`UserProfile.subject` est nullable) *(raffinement analyze — M4, lead 2026-12-02)*.
- `isFromCache` jamais vrai en vue filtrée.

### C. `SearchViewModel` (D3, D9)
- `filters` dans `SearchState` ; `OnOriginChange`/`OnSortChange`/`OnResetFilters` : annule debounce + `searchJob`, `++requestToken`, puis `searchFirstPage(term)` **immédiat** si terme valide, sinon mémorisation seule.
- `onQueryChange` **ne touche pas** aux filtres.
- `ProfileSource` injecté (Koin `viewModelOf` résout automatiquement).

### D. UI
- **Explorer** (`FeedScreen`) : `actions` de `LargeTopAppBar` = `QuizFilterResetAction` (TextButton « Réinitialiser », visible si actif) + `QuizFilterButton` (pastille = `activeCount`) + actions existantes. Les actions restent visibles en barre réduite ⇒ indicateur + reset accessibles pendant le défilement (D6). `FeedFilters` (segments de contenu) reste un item qui défile. Pas de barre de puces fixe (Q5=B).
- **Rechercher** (`SearchScreen`) : l'`IconButton(onClick = {}, enabled = false)` (l. 239) devient `QuizFilterButton` actif ; « Réinitialiser » s'insère dans la rangée d'en-tête (hors liste, donc fixe) quand actif (D13).
- **`QuizFilterSheet`** : `ModalBottomSheet` ; section « Origine » (groupe radio, `MINE` absent si `!canFilterMine`), section « Trier par » (options de l'onglet) ; application immédiate ; « Réinitialiser » en pied si actif ; `Modifier.selectableGroup()` + `Role.RadioButton` (accessibilité).
- **États** — **`MessageState`/`ErrorState` étendus d'un slot d'action** (bouton optionnel) avant réutilisation *(raffinement analyze — M6/M3, lead 2026-12-02)* : vide filtré ⇒ `MessageState(feed_filtered_empty)` + bouton « Réinitialiser » ; Rechercher : vide filtré avec terme ⇒ `search_filtered_empty` + « Réinitialiser » ; échec de rechargement filtré ⇒ liste vide + `ErrorState` + « Réessayer » + « Voir tous les quiz » ; hors ligne filtré ⇒ message réseau existant + « Réessayer » + « Voir tous les quiz » — **Explorer : `OnShowAllQuizzes` (= reset ⇒ vue par défaut feed/cache EXP-01) ; Rechercher : l'action navigue vers l'onglet Explorer** (navigation portée par l'écran, comme `OnProfileClick` ; l'état Rechercher — terme + filtres — survit via `saveState`, **aucun reset forcé** — décision lead 2026-12-02, M1).
- **Défilement** : `LaunchedEffect` collecte `scrollToTop` ⇒ `listState.scrollToItem(0)`.
- **Accessibilité** : content description du bouton = `filters_cd_button` (« Filtres et tri : %1$s, %2$d actifs ») ; pastille non annoncée séparément.

### E. i18n (2 langues, 3 dossiers ; base `values` = EN)
Clés nouvelles (FR / EN) : `filters_title` (Filtres et tri / Filters and sort), `filters_section_origin` (Origine / Origin), `filters_section_sort` (Trier par / Sort by), `filters_origin_all` (Tous / All), `filters_origin_official` (Officiels / Official), `filters_origin_community` (Communautaires / Community), `filters_origin_mine` (Mes quiz / My quizzes), `filters_sort_newest` (Plus récents / Newest), `filters_sort_relevance` (Pertinence / Relevance), `filters_sort_popular` (Populaires / Popular), `filters_sort_plant_count` (Nombre de plantes / Plant count), `filters_reset` (Réinitialiser / Reset), `filters_show_all` (Voir tous les quiz / See all quizzes), `filters_cd_button` — format « Filtres et tri : %1$s, %2$s » où `%2$s` vient de la **ressource plurielle** `filters_cd_active_count` (`<plurals>` : FR un → « %d actif », autres → « %d actifs » ; EN « %d active » — **jamais « 1 actifs »**, décision lead 2026-12-02, M8), `feed_filtered_empty` (Aucun quiz ne correspond à ces filtres. / No quiz matches these filters.), `search_filtered_empty` (Aucun quiz ne correspond à « %1$s » avec ces filtres. / No quiz matches “%1$s” with these filters.). `search_cd_filter` (« bientôt disponible ») est **supprimée** (remplacée par `filters_cd_button`).

### F. Tests (commonTest)
- `QuizSearchRemoteDataSourceTest` (MockEngine) : chaîne de requête pour chaque origine × tri ; **absence de `sort`** en `RELEVANCE` ; `author` seulement pour `MINE`.
- `FilteredQuizRepositoryNoCacheTest` (miroir `SearchRepositoryNoCacheTest`) : aucun appel au cache feed, hors ligne ⇒ erreur.
- `FeedViewModelFilterTest` : défaut ⇒ feed ; non défaut ⇒ search ; changement pendant chargement ⇒ seule la dernière réponse appliquée ; **changement pendant un `loadMore` en vol ⇒ drapeaux remis à zéro, pagination reprise** *(analyze M2)* ; **échec de rechargement avec liste conservée ⇒ liste vidée + erreur** *(analyze M3)* ; reset ⇒ feed page 0 ; `MINE` + déconnexion (et profil sans `subject`) ⇒ `ALL` *(analyze M4)* ; liste conservée pendant rechargement ; `scrollToTop` émis. *(Raffinement analyze, lead 2026-12-02.)*
- `SearchViewModelFilterTest` : filtre ⇒ requête immédiate (pas de debounce) ; changement de terme conserve les filtres ; reset garde le terme ; terme < 2 ⇒ aucune requête ; `RELEVANCE` par défaut.
- `QuizFiltersTest` : `activeCount` par onglet ; **défauts distincts par onglet** (ExploreDefault vs SearchDefault) et **options autorisées uniquement** — origines disponibles sans `MINE` si `!canFilterMine`, tris disponibles par onglet (jamais « Plus anciens » ni A–Z) : la feuille n'expose que ces listes (FR-017, décision lead 2026-12-02 — M6 ; couvre aussi partiellement M11).
- **FR-016 (cartes inchangées)** : preuve par **diff de tranche** — aucun fichier de carte (`QuizCard`, `SpeciesCard`, mappers d'affichage) modifié ; V1 vérifie le rendu inchangé sur appareil (nom, plantes, image ; ni pastille d'origine, ni compteur, ni auteur). (Décision lead 2026-12-02 — M5.)
- Existants (`FeedViewModelTest`, `SearchViewModelTest`, `SearchRepositoryNoCacheTest`, `SearchRemoteDataSourceTest`, `QuizCacheTest`) : verts **sans modification d'assertion** — seules les adaptations de construction **et de signatures de fakes/appels** (nouveaux paramètres, renommage du data source, `searchQuizzes`, fakes) sont permises — neutres d'assertion, comme T128 d'EXP-02A *(raffinement analyze — M5, lead 2026-12-02)*.

## Validation (quickstart.md à rédiger en phase tasks — V1..V14)

Prérequis : API EXP-02B locale (`mvn -DskipTests install` + relance + health), `mvn -N liquibase:update`, `./seed up --type prod` puis DEV `./seed up --type dev` (base déjà seedée : `./seed replay quiz:demo-quizzes` puis `./seed up --type dev` — `replay` exige un id ; seeder enrichi : 33 quiz, parties), **SDK 0.3.0 : développement via `includeBuild` ; validation finale = build depuis `api/sdk` au tag `sdk-v0.3.0` via l'`includeBuild` EXISTANT** — « publié » au sens de la décision lead **M1-b (2026-12-02, analyze M1)** : le build mobile ne résout jamais le dépôt Maven ; l'artifact packages GitHub (tag créé par `release.sh minor` côté api — analyze A3) sert aux consommateurs hors `includeBuild`.

| # | Scénario |
|---|---|
| V1 | Explorer sans choix = liste EXP-01 (contenu + ordre), aucune pastille |
| V2 | Officiels ⇒ 3 quiz officiels ; Communautaires ⇒ aucun officiel |
| V3 | Mes quiz (connecté, après création d'un quiz via API) ; masqué en anonyme ; déconnexion ⇒ Tous |
| V4 | Populaires ⇒ ordre des parties seedées ; Nombre de plantes ⇒ compteurs décroissants |
| V5 | Pastille + « Réinitialiser » visibles feuille fermée et pendant le défilement ; reset en un tap |
| V6 | Pagination > 20 sous tri, sans doublon |
| V7 | Changement rapide de filtre pendant chargement ⇒ aucun résultat périmé, pas de flash blanc |
| V8 | Hors ligne en vue filtrée ⇒ erreur + Réessayer + Voir tous les quiz ⇒ **Explorer : reset + vue cache EXP-01 ; Rechercher : navigation vers l'onglet Explorer, état Rechercher (terme + filtres) conservé au retour en ligne** (M1) |
| V9 | Vide filtré (Mes quiz sans quiz) ⇒ message dédié + Réinitialiser ; **Rechercher : terme + filtres ⇒ aucun résultat ⇒ `search_filtered_empty` (terme rappelé) + Réinitialiser (terme conservé, recherche relancée)** (M2) |
| V10 | Rechercher : terme sans tri = pertinence (V12 EXP-02A « pres fleur » rejoué) |
| V11 | Rechercher : terme + Populaires/Nombre de plantes ⇒ ordre remplacé, mêmes résultats |
| V12 | Rechercher : changement de terme conserve les filtres ; reset garde le terme ; filtre ⇒ requête immédiate |
| V13 | Filtres conservés au changement d'onglet ; perdus après relance de l'app |
| V14 | TalkBack : bouton annonce tri + nombre actifs ; feuille navigable |

## Gates

`./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` (code common touché), `./gradlew :androidApp:assembleDebug` ; `git status` : `shared/build.gradle.kts` toujours modifié par l'utilisateur et **jamais indexé** (`git add` par chemins explicites uniquement).

## Stratégie de branches et commits

Branche `feat/exp-02b-filtrer-trier-quiz` (mobile) ; commits : `build(deps): bump plantaludum api sdk to 0.3.0` ; `feat(explore): filter and sort quizzes from a bottom sheet` ; `feat(search): filter and sort search results` ; `docs(exp-02b): …`. Aucun commit sans gate verte ; jamais `git add -A`.

## Ordre d'exécution

1. Attendre l'API (tranches A–D) et le **SDK régénéré (api T177)** servi par `includeBuild` ; bump `libs.versions.toml` en 0.3.0 (cosmétique tant que la substitution est active — analyze M1).
2. A (domaine/data) + tests data → gate.
3. B (FeedViewModel) + tests → gate.
4. C (SearchViewModel) + tests → gate.
5. D + E (UI, i18n) → `assembleDebug`.
6. Validation V1..V14 sur SDK 0.3.0 **au tag `sdk-v0.3.0`** (checkout du tag dans `api/`, servi par l'`includeBuild` existant — décision lead M1-b 2026-12-02 ; l'artifact packages GitHub reste la référence publiée pour les consommateurs hors includeBuild).
7. Flow-back.

## Flow-back documentaire

- `specs/002-rechercher-quiz/` : la recherche accepte filtre + tri (EXP-02B) ; pertinence = défaut sans tri ; R7 « EXP-03 » → « EXP-02B (041) » ; « recherche d'espèce (EXP-02B) » → « recherche d'espèce (non planifiée) » ; checklist l. 24/38.
- `specs/001-parcourir-quiz-disponibles/` : vue par défaut inchangée, vues filtrées hors cache.
- KDoc `SearchQuizRemoteDataSource.kt:13` (« substring ») → FTS (supprimée avec la généralisation).
- `checklists/requirements.md` : cocher la section « À cocher en phase implement ».

## Choix contestables (validation lead)

- **C-M1 — Sémantique du menu tri sur Rechercher** : Pertinence (défaut) + Plus récents + Populaires + Nombre de plantes. « Plus récents » n'est pas exigé par Notion ; le retirer simplifierait le menu. Reco : le garder (parité Explorer).
- **C-M2 — Mutualisation du data source** : généraliser `SearchQuizRemoteDataSource` en `QuizSearchRemoteDataSource` dans `features/explore` (search dépend déjà d'explore) vs étendre celui de `search` en place (moins de churn de tests, mais dépendance explore → search). Reco : généraliser dans `explore`.
- **C-M3 — « Réinitialiser » dans la barre supérieure** (TextButton, visible en barre réduite) vs puce flottante / résumé défilant. Reco : barre supérieure (seul emplacement fixe sans en-tête fixe).
- **C-M4 — « Mes quiz » via `UserProfile.subject`** (sujet Keycloak = id API, vérifié) vs alias serveur `author=me`. Reco : `subject` (aucun changement de contrat).
- **C-M5 — Pastille = nombre de choix actifs** (0..2) vs simple point. Reco : nombre.
- **C-M6 — Pas de bouton « Appliquer »** dans la feuille (application immédiate). Reco : immédiat.
- **Statut (décision lead 2026-12-02 — M12)** : C-M1..C-M6 **adoptés** — les tranches du `tasks.md` (T180–T191) reprennent C-M2 (data source généralisé), C-M3 (reset en barre supérieure) et C-M5 (pastille comptée) ; la décision M4 entérine C-M5 ; M13 (état réel `FeedState`) et M14 (`authorId` résolu par le ViewModel = C-M4) closent les réserves. C-M1 (Plus récents sur Rechercher) et C-M6 suivent la spec Approved (FR-004, application immédiate §D).
- **Dette consignée (décision lead 2026-12-02 — analyze M1, option b)** : « includeBuild conditionnel (`-PusePublishedSdk`) + déclaration du dépôt Maven `plantaludum/api` » = **extension future, hors périmètre EXP-02B** (adjacente à C-A4 api). En attendant, « validation sur la version publiée » = build depuis `api/sdk` au **tag `sdk-v0.3.0`** via l'`includeBuild` existant — le build mobile ne résout jamais le dépôt Maven (c'est ainsi qu'il consomme le SDK aujourd'hui) ; le bump `libs.versions.toml` reste cosmétique tant que la substitution est active.
- **C-A1/A6 (question magasin) — clos le 2026-12-02** : confirmé par l'utilisateur, **aucune version publiée, aucun store** ⇒ aucune fenêtre de montée coordonnée n'est imposée par une 0.2.0 installée. Merge API, tag `sdk-v0.3.0`, `release.sh minor`, bump mobile et publication restent **sous go explicite** de l'utilisateur (non exécutés par la tranche).

## Révision 2026-12-04 (PLANT-47 — feedback user)

- **Explorer sans contrôles** : `FeedState`/`FeedAction`/`FeedViewModel` reviennent à EXP-01 ; le bouton, la pastille, le reset et la feuille sont retirés de `FeedScreen`. Les sections §D « Explorer » et les états filtrés feed-side de ce plan ne s'appliquent plus.
- ~~**Feuille Rechercher à application différée**~~ — **supersédé le 2026-12-05 (round 2)** : application en temps réel rétablie ; unique bouton outline « Réinitialiser », pleine largeur et toujours visible, qui remet les filtres appliqués au défaut sans fermer la feuille. `SearchState.draftFilters` est retiré.
- **Data** : `FilteredQuizRepository`/`DefaultFilteredQuizRepository` supprimés ; le data source `QuizSearchRemoteDataSource` reste partagé pour Recherche.
- **Round 3 (2026-12-06)** : feuille ouverte en pleine hauteur (`skipPartiallyExpanded = true`) ; barre de recherche custom fidèle à la Search bar M3 `522:9181` (56 dp, rayon 28, `surface-container-high`, loupe, sans trailing) ; le `SearchBar` M3 n'est pas retenu (conteneur plein écran).
- **Round 4 (2026-12-06)** : barre extraite en `components/QuizSearchBar` (stateless, décor dans le `decorationBox`, couleurs animées lues en `drawBehind`) ; croix d'effacement avec texte (dérogation à `522:9181`, `search_cd_clear` réintroduite) ; focus animé `surface-container-highest` + indicateur `primary` 2 dp.
- **Références** : `spec.md` §Révision 2026-12-04/05/06, `tasks.md` §Révision, `quickstart.md` V1–V15, `checklists/requirements.md` §8–§11.

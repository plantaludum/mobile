# Tasks: EXP-02B — Filtrer et trier les quiz (mobile)

**Input**: Design documents from `specs/003-filtrer-trier-quiz/`

**Prerequisites**: `spec.md`, `research.md`, `data-model.md`, `contracts/api-contract.md`, `plan.md`, `checklists/requirements.md`, `quickstart.md`

**Feature**: tranche `mobile` de EXP-02B (Notion **041**) — feuille de filtres M3 (origine + tri), pastille comptée, « Réinitialiser » en un tap, sur **Explorer et Rechercher**. Dépend de la tranche `api` (T160–T178, `api/specs/EXP-02B-filtrer-trier-quiz/tasks.md`) et du **SDK 0.3.0** (local via `includeBuild` pour le développement ; **validation finale = build depuis `api/sdk` au tag `sdk-v0.3.0` via l'`includeBuild` EXISTANT** — le build mobile ne résout jamais le dépôt Maven ; l'artifact packages GitHub sert aux consommateurs hors `includeBuild` [lead 2026-12-02, analyze M1 — option b]).

**Tests**: inclus (constitution : tests ; gates `:shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test`, `:androidApp:assembleDebug`).

**Repo tag**: chaque tâche porte `[mobile]` ; les tâches api (T160–T178) vivent dans `api/specs/EXP-02B-filtrer-trier-quiz/tasks.md`.

**Numérotation** : bloc partagé EXP-02B — dernier utilisé **T151** (EXP-02A, deux dépôts ; T152–T159 vérifiés libres) ; cette tranche occupe **T180–T196**, l'api **T160–T178**.

## Format: `[ID] [P?] [Story?] [mobile] Description`

- **[P]**: parallélisable (fichiers différents, pas de dépendance bloquante)
- **[Story]**: US1 (origine), US2 (tris), US3 (visible + reset), US4 (fluidité/hors ligne/non-régression)
- **Chemins** : relatifs à `mobile/` (`shared/src/commonMain/…`, `commonTest`)

---

## Phase 1: SDK + domaine / data (fondation US1/US2)

**Goal** : les paramètres du contrat 0.3.0 modélisés côté domaine, un data source généralisé, des repositories réseau-only.

**Préalable de tranche** : créer la branche `feat/exp-02b-filtrer-trier-quiz` depuis `main` (l'arbre n'est **pas** propre : `shared/build.gradle.kts` modifié par l'utilisateur + `specs/` non suivi — `git switch -c` conserve les modifications locales), committer `specs/003-filtrer-trier-quiz/` **par chemins explicites**, vérifier que la tranche api locale est verte et que `includeBuild("../api/sdk")` sert le SDK **régénéré (api T177)** (la substitution ignore la version du catalogue). **Lecture préalable obligatoire de `analysis.md`** avant toute tâche (§9 : nommage `FeedFilters` existant — prévoir des noms `QuizFilter*` ; `MessageState`/`ErrorState` à étendre ; premier `<plurals>` ; arbre non propre) [lead 2026-12-02, analyze].

- [x] T180 [US1/US2] [mobile] Bump `gradle/libs.versions.toml` : `plantaludum-apiSdk = "0.3.0"` (**après api T177** — le SDK régénéré contient `EDITORIAL`/`POPULARITY`/`PLANT_COUNT`, sans quoi `TypeSearchQuizzes.EDITORIAL` n'existe pas ; la dépendance réelle n'est pas « T160–T170 » [lead 2026-12-02, analyze M1/deps] ; le SDK 0.3.0 local sert via `includeBuild` — bump catalogue cosmétique tant que la substitution est active —, la version publiée attend T178). Domaine `features/explore/domain/QuizFilters.kt` : `QuizOrigin { ALL, OFFICIAL, COMMUNITY, MINE }`, `QuizSort { NEWEST, RELEVANCE, POPULAR, PLANT_COUNT }`, `ExploreDefault`/`SearchDefault`, `activeCount(default)`, `availableOrigins(canFilterMine)` et `availableSorts(tab)` (la feuille n'expose que les options autorisées — FR-017/M6) ; **`canFilterMine = profile?.subject != null`** (`UserProfile.subject` est `String?` : un profil sans `sub` enverrait `author = null` ⇒ « Mes quiz » = tous les communautaires) [lead 2026-12-02, analyze M4]. `QuizFiltersTest` : `activeCount` par onglet, **défauts distincts par onglet** (M11 partiel), options autorisées uniquement (`MINE` absente hors connexion **et pour un profil sans `subject`**, jamais « Plus anciens »/A–Z ; Explorer sans `RELEVANCE`, Rechercher avec). Gate : `./gradlew :shared:testAndroidHostTest --tests "*QuizFiltersTest"`.
- [x] T181 [US1/US2] [mobile] `features/explore/data/network/QuizSearchRemoteDataSource.kt` **NOUVEAU** (généralise et remplace `SearchQuizRemoteDataSource`, C-M2 adopté) : `searchQuizzes(name?, filters, authorId?, page, size)` → `apiClient.quizzes.searchQuizzes(...)` ; mapping origine → `type`/`author` (`OFFICIAL → EDITORIAL`, `COMMUNITY/MINE → USER_REGISTERED`, `author` **seulement** pour `MINE`), tri → `sort`/`direction` (**`RELEVANCE` ⇒ `sort` absent**), `includeTaxon = includeTaxonPreview = true` ; **`authorId` est fourni par le ViewModel** (`ProfileSource`/`UserProfile.subject`) et passé en paramètre — jamais résolu par le repository (M14, aligné sur le code vérifié) ; KDoc « recherche par mots (FTS) » (corrige la dérive « substring », flow-back). DI : `ExploreModule` fournit le data source ; `SearchModule` l'injecte ; `search_cd_filter` devient inutilisable (supprimée en T190). **Ajustements de signatures de fakes/appels autorisés s'ils sont neutres d'assertion** [lead 2026-12-02, analyze M5] ; alternative moins coûteuse **consignée** (non retenue en v1) : garder `SearchQuizRemoteDataSource` en façade de délégation au-dessus du data source généralisé, si le churn de tests s'avère trop lourd en implement.
- [x] T182 [US1] [mobile] `features/explore/domain/FilteredQuizRepository.kt` + `data/repository/DefaultFilteredQuizRepository.kt` **NOUVEAU** : `getQuizzes(filters, authorId, page, size)` → data source sans `name` ; **réseau uniquement** (aucune référence à `QuizLocalDataSource`/`replaceFeed`/`getCachedQuizzes`) ; métadonnées taxon via `TaxonMetadataResolver` (lecture seule). `features/search/domain/SearchQuizRepository.kt` + `DefaultSearchQuizRepository` : signature étendue `searchQuizzes(term, filters, authorId, page, size)` — inchangé sinon (défaut `SearchDefault` ⇒ requête EXP-02A identique hors `sort`).
- [x] T183 [US1] [mobile] Tests data : `QuizSearchRemoteDataSourceTest` (MockEngine) — chaîne de requête pour chaque origine × tri, **absence de `sort` en `RELEVANCE`**, `author` seulement pour `MINE`, `type` correct par origine ; `FilteredQuizRepositoryNoCacheTest` (miroir `SearchRepositoryNoCacheTest`) — aucun appel au cache feed, hors ligne ⇒ erreur remontée telle quelle, cache taxon lisible pour les cartes ; fakes existants adaptés **sans toucher aux assertions** (motif EXP-02A T128). Gate : `./gradlew :shared:testAndroidHostTest` ; commit `build(deps): bump plantaludum api sdk to 0.3.0` (+ le lot data si séparé).

**Checkpoint** : le domaine encode origine/tri/défauts/options autorisées ; un seul data source sert les deux onglets ; vues filtrées réseau-only prouvées par test.

---

## Phase 2: ViewModels — jeton d'annulation, retour en haut, reset (US4)

**Goal** : changement de filtre/tri = requête annulée, page 0, haut de liste, aucun mélange ; reset en un tap ; filtres par onglet.

- [x] T184 [US4] [mobile] `FeedViewModel` (D8/D12) : `requestToken` + annulation du `loadJob` en vol à chaque changement/reset (remplace la garde `if (loadJob?.isActive == true) return` **pour ces chemins seulement** ; `OnRetry`/`OnLoadMore` gardent leur garde) ; `reloadFirstPage(reason)` : liste courante **conservée à l'écran** (pas de champ `isRefreshing` — `FeedState` réel = `isLoading`/`isLoadingMore` ; liste non vide ⇒ indicateur discret, liste vide ⇒ `isLoading`, M13) **et remise à zéro de `isLoadingMore`/`loadMoreError`** — annuler un `loadNextPage` en vol ne doit pas bloquer la pagination de la nouvelle vue (sinon la garde de `loadNextPage` reste coincée à vrai) [lead 2026-12-02, analyze M2] ; **sur échec de rechargement avec liste conservée : VIDER la liste puis `error` ⇒ `ErrorState` + « Voir tous les quiz »** — jamais l'ancienne liste sous le nouveau filtre, pas d'échec silencieux [lead 2026-12-02, analyze M3] ; + `scrollToTopEvents` (canal one-shot) ; routage : `ExploreDefault` ⇒ feed (cache EXP-01 intact), sinon `FilteredQuizRepository.getQuizzes(filters, authorId, …)` ; réponse au jeton périmé ignorée ; `loadNextPage` capture jeton + chemin courant ; actions `OnOpenFilters`/`OnDismissFilters`/`OnOriginChange`/`OnSortChange`/`OnResetFilters`/`OnShowAllQuizzes` ; profil observé : `MINE` actif + **`subject` passant non-nul → nul** ⇒ `ALL` + rechargement (**uniquement sur cette transition**, pas à chaque émission de profil — sinon rechargement parasite) ; `canFilterMine = profile?.subject != null` dérivé [lead 2026-12-02, analyze M4] ; `isFromCache` jamais vrai en vue filtrée. Tests correspondants en T186 (`FeedViewModelFilterTest`) : pagination reprise après annulation d'un load en vol ; échec de rechargement filtré ⇒ liste vidée + erreur.
- [x] T185 [US4] [mobile] `SearchViewModel` : `SearchState.filters` (défaut `SearchDefault`) + `isFilterSheetOpen` + `canFilterMine` ; actions `OnOriginChange`/`OnSortChange`/`OnResetFilters`/`OnOpenFilters`/`OnDismissFilters` : annule debounce + `searchJob`, `++requestToken`, puis `searchFirstPage(term)` **immédiat** si terme valide, sinon mémorisation seule (terme < 2, D9) ; `onQueryChange` **ne touche pas aux filtres** (D3) ; « Réinitialiser » **garde le terme** et relance (FR-007) ; `ProfileSource` injecté (Koin `viewModelOf` résout automatiquement — M14). Hors ligne filtré : l'action « Voir tous les quiz » est **portée par l'écran** (navigation vers l'onglet Explorer — M1), pas par le ViewModel (l'état Rechercher survit via `saveState`).
- [x] T186 [US4] [mobile] Tests concurrence (temps virtuel `kotlinx-coroutines-test`) : `FeedViewModelFilterTest` — défaut ⇒ feed ; non-défaut ⇒ search ; **changement pendant chargement ⇒ seule la dernière réponse appliquée** ; **changement pendant un `loadMore` en vol ⇒ `isLoadingMore`/`loadMoreError` remis à zéro, la pagination de la nouvelle vue repart** [lead 2026-12-02, analyze M2] ; **échec de rechargement avec liste conservée ⇒ liste vidée + `error`** [lead 2026-12-02, analyze M3] ; reset ⇒ page 0 + feed ; `MINE` + déconnexion **et profil sans `subject`** ⇒ `ALL` + rechargement [lead 2026-12-02, analyze M4] ; **liste conservée pendant rechargement** (pas d'écran blanc) ; `scrollToTop` émis ; pagination filtrée sans mélange. `SearchViewModelFilterTest` — filtre ⇒ requête **immédiate** (pas de debounce) ; changement de terme **conserve les filtres** ; reset **garde le terme** ; terme < 2 ⇒ aucune requête ; `RELEVANCE` par défaut (aucun `sort` envoyé).
- [x] T187 [US4] [mobile] Régression : `FeedViewModelTest`, `SearchViewModelTest`, `SearchRepositoryNoCacheTest`, `SearchRemoteDataSourceTest`, `QuizCacheTest`, `FeedRemoteDataSourceTest` verts **sans modification d'assertion** (adaptations de construction **et de signatures de fakes/appels** seules : nouveaux paramètres, renommage du data source, `searchQuizzes(name?, filters, authorId?, page, size)` du data source, fakes `getQuizzes`/`searchQuizzes` — **neutres d'assertion, autorisées** [lead 2026-12-02, analyze M5]). Gate : `./gradlew :shared:testAndroidHostTest` + `:shared:iosSimulatorArm64Test` ; commit `feat(explore): filter and sort quizzes from a bottom sheet` (partie ViewModel) / `feat(search): filter and sort search results` (si séparé).

**Checkpoint** : les deux onglets filtrent/trient avec annulation et sans mélange (drapeaux `isLoadingMore`/`loadMoreError` remis à zéro, échec ⇒ liste vidée + erreur — analyze M2/M3) ; reset un tap ; Explorer par défaut intact (feed, cache, hors ligne).

---

## Phase 3: UI — feuille M3, pastille, reset, états, i18n (US3, Priority P1) 🎯

**Goal** : le critère Notion 3 tenu — choix visibles hors feuille (pastille comptée), réinitialisation en un tap depuis l'écran, états vides filtrés distincts.

- [x] T188 [US3] [mobile] `features/explore/presentation/filters/QuizFilterSheet.kt` — `ModalBottomSheet` M3 : section « Origine » (groupe radio, `MINE` absent si `!canFilterMine`), section « Trier par » (options de l'onglet), application **immédiate** (pas de bouton « Appliquer »), « Réinitialiser » en pied si actif ; **`Modifier.selectableGroup()` + `Role.RadioButton`** — groupes à choix unique annoncés/navigables au lecteur d'écran (M7). `QuizFilterButton.kt` — `BadgedBox` + `Lucide.Filter`, pastille = `activeCount`, content description `filters_cd_button` (tri courant + nombre d'actifs **au pluriel correct** — M3/M8). `QuizFilterResetAction.kt` — `TextButton` « Réinitialiser » visible seulement si actif.
- [x] T189 [US3/US4] [mobile] **Étendre `MessageState`/`ErrorState` avec un slot d'action** (bouton optionnel — composants EXP-01 réutilisés **après** extension minimale ; `MessageState` est privé et sans action, `ErrorState` n'offre que « Réessayer ») [lead 2026-12-02, analyze M6/M3]. `FeedScreen` : actions de la `LargeTopAppBar` = `QuizFilterResetAction` + `QuizFilterButton` + existantes — **visibles en barre réduite** ⇒ pastille et reset accessibles pendant le défilement (D6) ; placer reset/filtre **hors** du `if (profile != null)` qui conditionne l'`AvatarButton` ; le composable existant `FeedFilters` (segments de contenu) garde son nom — nouveaux états/composants en `QuizFilter*` (homonymie évitée, analyze §9) ; pas de barre de puces fixe (Q5=B). `SearchScreen` : l'`IconButton(onClick = {}, enabled = false)` devient `QuizFilterButton` actif ; « Réinitialiser » dans la rangée d'en-tête (hors liste, donc fixe, D13). Défilement : `LaunchedEffect` collecte `scrollToTop` ⇒ `listState.scrollToItem(0)`. États : vide filtré ⇒ `MessageState(feed_filtered_empty)` + « Réinitialiser » ; **Rechercher : terme + filtres ⇒ aucun résultat ⇒ `search_filtered_empty` (terme rappelé) + « Réinitialiser » (terme conservé, M2)** ; **échec de rechargement filtré (T184/M3) ⇒ liste vide + `ErrorState` + « Réessayer » + « Voir tous les quiz »** ; hors ligne filtré ⇒ message réseau + « Réessayer » + « Voir tous les quiz » — **Explorer : reset ⇒ feed/cache EXP-01 ; Rechercher : navigation vers l'onglet Explorer, état Rechercher conservé (M1)**.
- [x] T190 [P] [US3] [mobile] i18n (3 dossiers `values`, `values-en`, `values-fr`) : **toutes** les clés FR-015 — `filters_title`, `filters_section_origin`, `filters_section_sort`, `filters_origin_*`, `filters_sort_*`, `filters_reset`, `filters_show_all`, `filters_cd_button`, `feed_filtered_empty`, `search_filtered_empty`, plus la **ressource plurielle `filters_cd_active_count`** (FR : un « %d actif », autres « %d actifs » ; EN « %d active » — jamais « 1 actifs », M8) ; **supprimer** `search_cd_filter` (« bientôt disponible », remplacée). SC-006 : chaque clé dans les trois dossiers.
- [x] T191 [mobile] Gates : `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` (code common touché), `./gradlew :androidApp:assembleDebug` ; **preuve FR-016** : `git diff --stat` de la tranche — **aucun fichier de carte** (`QuizCard`, `SpeciesCard`, mappers d'affichage) modifié (M5) ; `git status` : `shared/build.gradle.kts` toujours modifié par l'utilisateur et **jamais indexé** (`git add` par chemins explicites uniquement).

**Checkpoint** : feuille M3 + pastille + reset livrés sur les deux onglets ; états vides filtrés distincts (dont « terme + filtres ») ; hors ligne filtré honnête (M1) ; i18n complète et plurielle ; APK assemble.

---

## Phase 4: Quickstart + validation sur appareil (V1–V14)

- [x] T192 [mobile-docs] Quickstart `specs/003-filtrer-trier-quiz/quickstart.md` **écrit en phase tasks (2026-12-02, avec ce fichier)** : V1–V14 incluant le scénario élargi **V9 « terme + filtres → aucun résultat » (M2)** et **V8 navigation hors ligne Rechercher → Explorer (M1)** ; prérequis : instance **8081 relancée depuis la branche api** — **`mvn -DskipTests install` INDISPENSABLE après checkout** (leçon EXP-02A, `diagnostic-v12-unaccent.md` : l'instance servait un jar `~/.m2` périmé) — puis `mvn -N liquibase:update`, seeds PROD+DEV enrichis (`./seed up --type prod` ; replay **par id** : `./seed replay quiz:demo-quizzes`), SDK 0.3.0 — **prérequis SDK aligné au raffinement** [lead 2026-12-02, analyze M1-b] : développement via `includeBuild`, validation finale depuis `api/sdk` **au tag `sdk-v0.3.0` via l'`includeBuild` existant** (l'artifact packages GitHub sert aux consommateurs hors includeBuild).
- [ ] T193 [US1..US3] [mobile] Validation sur appareil/émulateur **V1–V12** (API locale migrée + seedée, **SDK 0.3.0 = build depuis `api/sdk` au tag `sdk-v0.3.0` via l'`includeBuild` existant** — « publié » au sens M1-b [lead 2026-12-02, analyze M1] ; en attendant le tag, valider sur `includeBuild` local et revalider V1+V10 au tag) : Explorer par défaut intact (V1, cartes inchangées) ; origines (V2), Mes quiz (V3), tris sur base enrichie (V4), pastille + reset (V5), pagination > 20 (V6), concurrence (V7), hors ligne filtré (V8), vides filtrés (V9), pertinence inchangée (V10), tri explicite sur Rechercher (V11), reset garde le terme (V12).
- [ ] T194 [US1..US4] [mobile] Validation **V13–V14** (**même nature de SDK que T193 : tag `sdk-v0.3.0` via `includeBuild`** — M1-b) : rétention des filtres par onglet (défauts distincts Explorer/Rechercher) et perte après kill/relance de l'app (V13) ; TalkBack — le bouton annonce le tri courant et le nombre d'actifs **au pluriel correct** (« 1 actif », « 2 actifs »), la feuille expose des groupes radio annoncés/navigables, « Mes quiz » masqué hors connexion (V14). Consigner les écarts en flow-back (T195).

**Checkpoint** : V1–V14 verts sur l'appareil avec l'API 0.3.0 migrée + seedée et le SDK consommé **au tag `sdk-v0.3.0` via `includeBuild`** (M1-b) ; trois critères Notion + hors ligne + Rechercher démontrés (SC-007).

---

## Phase 5: Flow-back croisé (après validation, miroir `api` T160–T178)

- [x] T195 [api+mobile] Flow-back documentaire croisé (volet mobile fait le 2026-12-02 : specs 001/002 + KDoc + libellés ; volet `api/specs/EXP-02A-rechercher-quiz/` laissé au dépôt api) : `specs/002-rechercher-quiz/` — la recherche accepte désormais filtre + tri (EXP-02B/041), pertinence = défaut sans tri ; « EXP-03 » → « EXP-02B (041) » ; « recherche d'espèce (EXP-02B) » → « recherche d'espèce (non planifiée) » ; checklist l. 24/38. `specs/001-parcourir-quiz-disponibles/` — vue par défaut inchangée, vues filtrées hors cache. `api/specs/EXP-02A-rechercher-quiz/` — la branche FTS honore un tri explicite (Q6=C). KDoc « substring » → FTS (vérifier la suppression effective en T181). Cocher les deux checklists EXP-02B (sections « À cocher en phase implement ») ; consigner les résultats de validation (V1–V14, écarts éventuels).
- [x] T196 [api+mobile] **C-A1/A6 au go user** : avant la publication `sdk-v0.3.0` (api T178 = `release.sh minor` **depuis `main`** — analyze A3) et tout déploiement, faire trancher par l'utilisateur « **l'application 0.2.0 est-elle publiée en magasin ?** » ; consigner la réponse dans les deux `plan.md` (statut C-A1 — « à confirmer au go user » jusqu'ici) ; si une version 0.2.0 est publiée ⇒ déployer la montée coordonnée **en bloc** (plan api §Versionnement : merge API → publication SDK → bump mobile → déploiement API → `liquibase:update`) ; sinon procéder normalement. **« Validation sur la 0.3.0 publiée » = build depuis `api/sdk` au tag `sdk-v0.3.0` via l'`includeBuild` EXISTANT** (le build mobile ne résout jamais le dépôt Maven — c'est ainsi qu'il consomme le SDK aujourd'hui) ; la dette « includeBuild conditionnel (`-PusePublishedSdk`) + dépôt Maven `plantaludum/api` » est **consignée comme extension future (adjacente à C-A4 api), hors périmètre** [lead 2026-12-02, analyze M1 — option b]. Relire spec ↔ plan ↔ tasks (le lead peut relancer `/speckit.analyze`).

**Checkpoint final** : flow-back coté ; specs antérieures alignées sur EXP-02B ; la question magasin est tranchée et consignée ; plus aucune attente « EXP-03 » vivante.

---

## Dependencies & Execution Order

- **Phase 1** après la tranche api locale verte **et le SDK régénéré (api T177 — dépendance corrigée [lead 2026-12-02, analyze M1/deps])** ; T180 (bump + domaine) → T181 (data source) → T182 (repositories) → T183 (tests) séquentiels (mêmes fichiers en cascade), T180 partiellement parallélisable avec T181 (fichiers distincts).
- **Phase 2** après la Phase 1 (repositories signés) ; T184 ∥ T185 (ViewModels distincts), T186 après les deux, T187 en clôture.
- **Phase 3** après la Phase 2 (actions/états existants) ; T188 ∥ T190 (UI vs ressources) ; T189 après T188 ; T191 en clôture de phase.
- **Phase 4** : T192 **déjà fait** (écrit en phase tasks, prérequis SDK aligné M1-b) ; T193/T194 exigent l'API locale migrée + seedée (api T160–T176) et le tag `sdk-v0.3.0` (api T178 — consommé via `includeBuild` au checkout du tag, M1-b ; l'artifact packages GitHub sert aux consommateurs hors includeBuild) — en attendant le tag, valider sur `includeBuild` local et revalider V1+V10 au tag [lead 2026-12-02, analyze M1].
- **Phase 5** après la validation device et le merge éventuel ; T196 **avant** la publication SDK si elle n'a pas eu lieu.
- **Parallèle** : T188 ∥ T190 ; T193 peut chevaucher la phase api T172–T175 (données enrichies déjà en base dev locale).

## Implementation Strategy

- **MVP First** : livrer Explorer complet (feuille + pastille + reset + états) puis Rechercher — chaque onglet est démontrable seul ; le domaine/data est commun dès la Phase 1.
- **Incremental Delivery** : chaque phase laisse ses gates vertes ; aucune régression d'assertion sur les tests EXP-01/02A (adaptations de construction **et de signatures de fakes/appels** permises, neutres d'assertion — [lead 2026-12-02, analyze M5]) ; le cache du feed n'est ni lu ni écrit hors vue par défaut (test dédié T183).
- Aucun commit sans gate verte ; jamais `git add -A` (`shared/build.gradle.kts` = fichier utilisateur, jamais indexé) ; push **sans merge** (décision au lead).

## Notes

- **SDK 0.3.0 = montée coordonnée** : 0.2.0 ne peut pas lire `type = EDITORIAL` (désérialisation stricte) — le bump accompagne le déploiement API ; la validation finale se fait sur la version **publiée**, définie comme **le tag `sdk-v0.3.0` servi par l'`includeBuild` existant** (le build mobile ne résout jamais le dépôt Maven — décision lead M1-b 2026-12-02 ; l'artifact packages GitHub reste la référence publiée pour les consommateurs hors includeBuild ; dette includeBuild conditionnel consignée, adjacente à C-A4).
- Le tri `RELEVANCE` n'envoie **pas** `sort` (0.3.0 sans défaut) ; le serveur ordonne alors par pertinence (FTS) ou `CREATED_AT DESC`.
- `authorId` vient toujours du ViewModel (`ProfileSource`), jamais du repository (M14, vérifié sur le code : `FeedViewModel` observe déjà `ProfileSource`, aucun repository ne l'injecte).
- Pas de nouvelle persistance : les filtres vivent en mémoire du ViewModel (survie au changement d'onglet via `saveState`, perte à la mort du process — D8, V13).
- `implement` ne démarre qu'après validation lead et `/speckit.analyze` sans divergence critique/élevée.

## Implémentation — tranche mobile (2026-12-02)

**Branche** : `feat/exp-02b-filtrer-trier-quiz`, créée depuis `main@cb08b31`, **non mergée** ; le fichier utilisateur `shared/build.gradle.kts` n'est jamais indexé (`git add` par chemins explicites).

**Commits** : `d56102c docs(exp-02b): add filter and sort quiz specs` (specs seules — arbre non propre, `shared/build.gradle.kts` de l'utilisateur conservé hors index) ; `6ce682b build(deps): bump plantaludum api sdk to 0.3.0` (catalogue seul) ; `4f41feb feat(explore,search): filter and sort quizzes from a bottom sheet` (domaine/data, ViewModels, UI, i18n, tests, navigation) ; puis le présent commit `docs(exp-02b): record the implementation gates and validation scope`.

**Gates réelles** :

| Commande | Résultat |
|---|---|
| `./gradlew :shared:testAndroidHostTest` | **SUCCESS** — 111 tests, 0 échec (dont `QuizFiltersTest` 6, `QuizSearchRemoteDataSourceTest` 8, `FilteredQuizRepositoryNoCacheTest` 6, `FeedViewModelFilterTest` 11, `SearchViewModelFilterTest` 6, `QuizEnumToleranceTest` 2 — C-A4) |
| `./gradlew :shared:iosSimulatorArm64Test` | 111 tests, **1 échec pré-existant** : `SharedCommonTest.gbifOccurrenceTest` (`DarwinHttpRequestException`, NSURLError -1202 certificat GBIF production) — reproduit à l'identique sur `main` (worktree jetable) sans nos changements ⇒ environnemental, hors périmètre |
| `./gradlew :androidApp:assembleDebug` | **SUCCESS** |

**Preuve SDK 0.3.0 via `includeBuild`** : `./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath` affiche `org.plantaludum:plantaludum-api-kotlin-sdk:0.3.0 -> project :sdk (by composite build)`. La compilation utilise la surface 0.3.0 (`TypeSearchQuizzes.EDITORIAL`, `POPULARITY`, `PLANT_COUNT`, `sort` nullable) ; `QuizSearchRemoteDataSourceTest` désérialise un payload `EDITORIAL`.

**Dérives et points consignés** :

- **C-M2 adopté** : `SearchQuizRemoteDataSource` supprimé, remplacé par `QuizSearchRemoteDataSource` (`features/explore`) consommé par `DefaultSearchQuizRepository` et `DefaultFilteredQuizRepository` ; aucune façade de délégation conservée. DI : `ExploreModule` fournit le data source et le repository filtré, `SearchModule` injecte les deux et reçoit `ProfileSource` de l'auth.
- **M5 respecté** : seules les constructions, signatures de fakes et appels changent dans les tests EXP-01/EXP-02A ; aucune assertion modifiée.
- **T193/T194 non exécutées** : aucun émulateur/appareil attaché à l'environnement de la tranche (`adb devices` vide) et l'instance 8081 de l'utilisateur (ancien code) doit rester intacte. Scénario V1–V14 prêt dans `quickstart.md` (API de branche sur port scratch, SDK au tag `sdk-v0.3.0`).
- **T195 fait (volet mobile, 2026-12-02)** : KDoc « substring » supprimé avec l'ancien data source ; libellés EXP-02A « par son titre » harmonisés dans les trois dossiers ; `specs/002-rechercher-quiz/` (spec/plan/research/checklist) réaligné — filtres+tri livrés, pertinence par défaut sans tri, « EXP-03 » → « EXP-02B (041) », « recherche d'espèce (EXP-02B) » → « non planifiée » ; `specs/001-parcourir-quiz-disponibles/plan.md` reçoit le flow-back « vue par défaut inchangée, vues filtrées hors cache ». Seul le volet `api/specs/EXP-02A-rechercher-quiz/` (tri explicite honoré par la FTS) reste au dépôt `api/` (interdit dans cette tranche).
- **T196** : C-A1/A6 confirmé par l'utilisateur le 2026-12-02 — **aucune version publiée, aucun store** ⇒ aucune fenêtre de montée coordonnée imposée par une 0.2.0 installée. Consigné côté mobile (`plan.md`, `checklists/requirements.md`) et côté api (commit `a6291d8`, hors de cette tranche) ; merge, tag `sdk-v0.3.0` et publication restent sous go explicite de l'utilisateur.
- **C-A4 (tolérance d'enum, api `b97f6c6`) revérifiée le 2026-12-02** : l'`includeBuild` consomme le SDK régénéré ; aucun `when` mobile ne porte sur les enums de modèles listés (`QuizMapper.toQuiz` ignore `type`/`visibility`, les cartes n'affichent pas l'origine — FR-016), donc **aucune branche à ajouter**. Comportement consigné et figé par `QuizEnumToleranceTest` : un quiz d'origine/visibilité inconnue s'affiche comme une carte normale ; un item de feed de type inconnu n'est gardé que s'il porte un payload quiz (règle existante).
- `isLoadingMore`/`loadMoreError` remis à zéro au rechargement (M2) et échec de rechargement filtré ⇒ liste vidée + `ErrorState` + « Voir tous les quiz » (M3) sont couverts par `FeedViewModelFilterTest` ; `canFilterMine = profile?.subject != null` (M4) est couvert côté Explorer et Rechercher.

## Révision — user feedback 2026-12-04 (PLANT-47)

Décisions confirmées par l'utilisateur : Explorer sans aucune UI de filtres/tris ; feuille de filtres/tri sur **Rechercher uniquement**, avec la rangée du design (`841:4265` : « Réinitialiser » outline + « Appliquer » primary) et **application différée**.

- [x] **R1 — Explorer** : bouton, pastille, reset, déclencheur de feuille et feuille retirés de `FeedScreen` ; `FeedState`/`FeedAction`/`FeedViewModel` ramenés à EXP-01 (plus de `filters`, `draft`, jeton, `scrollToTopEvents`, réconciliation `MINE`) ; `ExploreModule` nettoyé ; `FilteredQuizRepository`/`DefaultFilteredQuizRepository` supprimés (le data source `QuizSearchRemoteDataSource` reste, pour Recherche).
- [x] **R2 — Rechercher** : entrée conservée (`ListFilter` + badge) ; `SearchState.draftFilters` et actions `OnOpenFilters`/`OnDismissFilters`/`OnOriginChange`/`OnSortChange`/`OnResetFilters`/`OnApplyFilters`/`OnClearFilters` ; « Réinitialiser » remet le brouillon au défaut, « Appliquer » commit + ferme + relance immédiatement, fermeture = abandon, état vide filtré = reset immédiat à un tap.
- [x] **R3 — i18n** : `filters_apply` (Appliquer / Apply) ajoutée aux 3 dossiers ; `feed_filtered_empty` supprimée ; `filters_cd_active_count` (pluriel « 1 actif ») inchangé.
- [x] **R4 — Tests** : `FeedViewModelFilterTest` et `FilteredQuizRepositoryNoCacheTest` retirés avec le chemin feed filtré (17 tests) ; `FeedViewModelTest` revenues à `FeedViewModel(repo, profileSource)` ; `SearchViewModelFilterTest` réécrit autour du brouillon et d'`OnApplyFilters` (8 tests).
- [x] **R5 — Gates** : `:shared:testAndroidHostTest` **96/96** ; `:androidApp:assembleDebug` **SUCCESS** ; `:shared:iosSimulatorArm64Test` 96 tests avec l'unique échec pré-existant `SharedCommonTest.gbifOccurrenceTest` (certificat GBIF production, hors périmètre).
- [x] **R6 — Docs** : `spec.md` (révision datée, US3, FR-001..FR-015, SC-003, Q6), `quickstart.md` V1–V14, `checklists/requirements.md` §8, flow-backs `specs/001` et `specs/002` (Rechercher seul).
- [ ] **R7 — Validation appareil** des scénarios révisés (V1, V5, V7, V12–V14) : non exécutée, aucun émulateur/appareil attaché.

## Révision round 2 — user feedback 2026-12-05 (PLANT-47)

Décisions confirmées : suppression de « Appliquer » et retour à l'application **en temps réel** ; « Réinitialiser » outline **seul**, pleine largeur et **toujours visible** en bas de la feuille ; reset des filtres appliqués immédiat, feuille ouverte.

- [x] **R8 — Rechercher** : `SearchState.draftFilters` retiré ; `OnApplyFilters`/`OnClearFilters` retirés ; `OnOriginChange`/`OnSortChange`/`OnResetFilters` appliquent immédiatement via `applyFilters` (annulation de la requête en cours, page 0, haut de liste, hors debounce, terme conservé) ; l'état vide filtré utilise `OnResetFilters`.
- [x] **R9 — Feuille** : rangée à deux boutons remplacée par un unique `OutlinedButton` « Réinitialiser », pilule M3, 48 dp, pleine largeur, toujours visible ; plus de condition sur l'état actif.
- [x] **R10 — i18n** : `filters_apply` supprimée des 3 dossiers ; 61 chaînes par dossier ; pluriel `filters_cd_active_count` inchangé.
- [x] **R11 — Tests** : `SearchViewModelFilterTest` réécrit pour l'application directe (8 tests) ; gate **96/96** ; `:androidApp:assembleDebug` OK ; iOS 96 tests avec l'unique échec pré-existant GBIF.
- [x] **R12 — Docs** : `spec.md` (révision 2026-12-04 marquée supersédée sur l'application différée + §Révision 2026-12-05), `quickstart.md` V1–V14, `checklists/requirements.md` §8/§9, flow-back `specs/002` (plus de mention Apply), bannières `plan.md`/`data-model.md`/`contracts`.
- [ ] **R13 — Validation appareil** (V5, V7, V12–V14) : non exécutée, aucun émulateur attaché.

## Révision round 3 — user feedback 2026-12-06 (PLANT-47)

Demandes : bottom sheet ouverte en pleine hauteur ; barre de recherche conforme à la Search bar M3 `522:9181`, sans éléments trailing ; flux inchangé.

- [x] **R14 — Feuille pleine hauteur** : `rememberModalBottomSheetState(skipPartiallyExpanded = true)` sur `ModalBottomSheet` ; contenu adapté à la hauteur (wrap), scroll vertical de sécurité pour les écrans courts.
- [x] **R15 — Barre de recherche M3** : `SearchField` remplacé par un composable custom fidèle à `522:9181` (Surface 56 dp / rayon 28 / `surface-container-high`, loupe 40 dp, `BasicTextField` `bodyLarge`, padding 20 dp, aucun trailing) ; `SearchBar` M3 écarté (conteneur plein écran, restructurerait le flux) — choix documenté.
- [x] **R16 — i18n** : `search_cd_clear` supprimée des 3 dossiers (60 chaînes) ; placeholder et description d'accessibilité conservés.
- [x] **R17 — Gates/docs** : `:shared:testAndroidHostTest` **96/96**, `:androidApp:assembleDebug` OK ; `spec.md` §Révision 2026-12-06 + FR-018, `quickstart.md` V5/V15, `checklists` §10, flow-back `specs/002`.
- [ ] **R18 — Validation appareil** (V5, V15, V14) : non exécutée, aucun émulateur attaché.

## Révision round 4 — user feedback 2026-12-06 (PLANT-47)

Demandes : refactor/optimisation Compose de la barre ; croix d'effacement quand il y a du texte (dérogation à la maquette) ; effet de focus M3.

- [x] **R19 — Refonte** : extraction de `components/QuizSearchBar.kt` (stateless, `modifier` + `interactionSource` optionnel, KDoc) ; la pilule est le `BasicTextField` (décor dans `decorationBox`), fond/indicateur dessinés en `drawBehind` (lecture des couleurs animées en phase de dessin) ; `textStyle`/`cursorBrush` mémorisés ; `SearchField` réduit à la rangée barre + bouton filtre.
- [x] **R20 — Croix** : `IconButton` `Lucide.X` uniquement si le terme est non vide, `onQueryChange("")` ; `search_cd_clear` réintroduite (FR « Effacer la recherche », EN/défaut « Clear the search ») — 61 chaînes par dossier.
- [x] **R21 — Focus** : `collectIsFocusedAsState` ; `animateColorAsState` `surfaceContainerHigh → surfaceContainerHighest` + indicateur `primary` 2 dp (fondu sur sa propre teinte) ; IME « Rechercher » retire le focus.
- [x] **R22 — Tests** : `SearchViewModelTest.clearingTheFieldReturnsToTheInvitationAndCancelsTheSearch`, `SearchViewModelFilterTest.clearingTheTermKeepsTheAppliedFilters`.
- [x] **R23 — Gates/docs** : `:shared:testAndroidHostTest` **98/98** (0 échec), `:androidApp:assembleDebug` **SUCCESS** ; `spec.md` FR-018 + §Round 4, `quickstart.md` V15, `checklists` §11, `plan.md`, flow-back `specs/002`.
- [ ] **R24 — Validation appareil** (V15 croix/focus, V14 TalkBack) : non exécutée, aucun émulateur attaché.

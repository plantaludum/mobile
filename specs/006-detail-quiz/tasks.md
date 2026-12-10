# Tasks: EXP-04 — Écran « Quiz Detail » (mobile)

**Input**: Design documents from `specs/006-detail-quiz/`

**Prerequisites**: `spec.md` (Specified, décisions D1..D9 du 2026-12-09), `plan.md` (**gate 2 passée**, C-M1..C-M7 arrêtés, §E amendé M-1), `checklists/requirements.md` (exigences vérifiées ; M-1 arbitré, M-2..M-9 = précisions et notes)

**Feature**: tranche `mobile` de EXP-04 (Linear **PLANT-46** + volet affichage **PLANT-59**). Un tap sur le corps d'une `QuizCard` (Explorer, Rechercher, favoris) ouvre un écran poussé `QuizDetailRoute`, alimenté par **un seul appel** `QuizzesApi.getQuizDetail(id)` (SDK api **0.6.0**, `includeBuild`). L'écran rend les noms, **jusqu'à 3 images par espèce** et, au tap sur une image, le panneau « Informations » (rangées masquées une à une). Les espèces encore en cours de remplissage côté API (`PENDING`) affichent un squelette ; le ViewModel re-sollicite l'endpoint **≤ 3 fois / 3 s**. Le cœur réutilise le store EXP-05 ; « Lancer une partie » est un placeholder à **un seul point de branchement**. **Aucune migration Room, aucune nouvelle dépendance, aucune route HTTP ad hoc.**

**Tests**: `commonTest` (fakes, `MockEngine`, `kotlinx-coroutines-test` en temps virtuel) ; `androidHostTest` pour l'`actual` Android du formateur (`java.text`) ; `iosTest` pour l'`actual` iOS (`NSDateFormatter`). Gates : `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` (**obligatoire** : seul à exécuter l'`actual` iOS), `./gradlew :androidApp:assembleDebug`.

**Repo tag**: chaque tâche porte `[mobile]` ; les tâches api (**T320–T356**) vivent dans `api/specs/EXP-04-detail-quiz/tasks.md`.

**Numérotation**: bloc EXP-04. Dernier ID utilisé côté mobile : **T305** (EXP-05) ; cette tranche occupe **T360–T383**, l'api **T320–T356** ; **T306–T359** restent libres. Aucun ID réutilisé.

**Dépendance inter-dépôts**: le détail **ne compile pas** avant que la tranche api ait produit le SDK 0.6.0 (**api T348**), consommé via `includeBuild("../api/sdk")`. Ordre de déploiement : **API EXP-04 déployée avant l'app**. Le SDK api **n'est pas publié** (publication différée, décision utilisateur du 2026-12-09).

## Format: `[ID] [P?] [Story?] [mobile] Description`

- **[P]**: parallélisable (fichiers différents, pas de dépendance bloquante)
- **[Story]**: US1 (ouvrir le détail depuis une carte), US2 (espèces, images, panneau), US3 (favori visible/modifiable), US4 (« Lancer une partie »)
- **Chemins**: relatifs à `mobile/` (`shared/src/commonMain/…`, `commonTest`, `androidHostTest`, `iosTest`)
- **Gate de lot**: `./gradlew :shared:testAndroidHostTest` ; **un commit par lot vert**, `git add` par chemins explicites

## Couverture FR → tâches

| FR | Tâches |
|---|---|
| FR-001 (tap corps ⇒ détail, anonyme compris ; cœur indépendant) | T374, T375, T381 (V1/V2) |
| FR-002 (titre, auteur/badge/rien, « N espèces », liste, bouton ; pas d'icône `97:2812`) | T376, T377, T381 (V3/V11) |
| FR-003 (noms + jusqu'à 3 images servies, attribution, aucun choix mobile) | T366, T376, T381 (V3) |
| FR-004 (panneau au tap, rangées masquées une à une, zéro rangée ⇒ pas de bascule) | T362, T376, T381 (V3/V5) |
| FR-005 (pays localisé depuis `countryCode`, localisation brute) | T361, T362, T381 (V6) |
| FR-006 (favori = store EXP-05, `toQuiz()`, aucun `isLiked`) | T366, T370, T371, T381 (V7) |
| FR-007 (« Lancer une partie » actif, placeholder, `onPlayClick` unique) | T370, T377, T381 (V10) |
| FR-008 (hors ligne : instantané favori sans panneau ; non-favori ⇒ erreur) | T368, T371, T377, T381 (V8) |
| FR-009 (états loading/erreur/retry/404/offline, retour) | T370, T377, T381 (V9) |
| FR-010 (SDK 0.6.0, `getQuizDetail` seul, aucun paramètre) | T365, T367, T371 |
| FR-011 (i18n 3 dossiers, libellés d'écran avec état) | T373, T377 |
| FR-012 (aucune écriture du cache taxon/Room) | T368, T371 |
| FR-013 (valeurs sources non traduites, URL absente, formats de locale) | T362, T376 |
| FR-014 (≤ 3 relances × 3 s tant que `PENDING`, silencieuses, annulées à la sortie) | T370, T371, T381 (V4) |

---

## Phase 1: Setup

- [x] T360 [mobile] **Préalable de tranche** : créer `feat/exp-04-detail-quiz` depuis `main` (`mobile`, arbre propre — `git status` ne montre que `specs/006-detail-quiz/`), committer `specs/006-detail-quiz/` **par chemins explicites** ; baseline `./gradlew :shared:testAndroidHostTest` et `./gradlew :shared:iosSimulatorArm64Test` (consigner l'échec **pré-existant** `SharedCommonTest.gbifOccurrenceTest` s'il se reproduit — certificat GBIF, hors périmètre) ; vérifier que `includeBuild("../api/sdk")` est actif (`./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath`) et que **le checkout `api/` de la branche EXP-04 est à jour** (le SDK 0.6.0 n'existe qu'après api T348) ; **vérifier les icônes Lucide** attendues par le panneau (`CircleUserRound`, `Earth`, `Calendar`, `Clock4`, `Database`, `ChevronRight`) dans `icons-lucide` — repli prévu : tracé local dans `core/ui/icons` (précédent `HeartFilled`). **Aucun fichier source touché en setup.** *(plan §G, §Ordre d'exécution)*

**Checkpoint** : baseline verte (ou échec GBIF pré-existant identifié), SDK composite actif, icônes disponibles ou repli décidé.

---

## Phase 2: E — Formateur de locale et rangées d'information (US2, Priority P1)

**Goal** : le pays s'affiche dans la langue de l'appareil depuis `countryCode`, la localisation et l'institution restent **brutes**, et les rangées du panneau sont calculées par une **fonction pure** testable sans rendu. Indépendant de l'API : livrable seul.

- [x] T361 [US2] [mobile] **`LocaleFormatter` `expect/actual`** (NOUVEAU) : `shared/src/commonMain/kotlin/org/plantaludum/mobileapp/core/i18n/LocaleFormatter.kt` — `expect object LocaleFormatter { fun countryName(isoCode: String): String?; fun formatDate(isoDate: String): String; fun formatTime(isoTime: String): String }` (KDoc : entrée invalide ⇒ `null` pour pays/heure, valeur brute pour la date, **jamais d'exception**). `shared/src/androidMain/.../core/i18n/LocaleFormatter.android.kt` — `java.util.Locale("", code).getDisplayCountry(Locale.getDefault())` (vide ⇒ `null`) ; date `java.text.DateFormat.getDateInstance(DateFormat.MEDIUM, loc)`, heure `SimpleDateFormat("HH:mm", loc)` — **instanciés par appel** (non thread-safe), **`java.time` interdit** (`minSdk 24`, **pas de desugaring**). `shared/src/iosMain/.../core/i18n/LocaleFormatter.ios.kt` — `NSLocale.currentLocale.displayNameForKey(NSLocaleCountryCode, code)`, `NSDateFormatter` (date moyenne, heure courte). Heure affichée = **heure locale du lieu, secondes retirées**. *(plan §E ; FR-005/FR-013 ; M-1)*

- [x] T362 [US2] [mobile] **Rangées du panneau** : `shared/src/commonMain/kotlin/org/plantaludum/mobileapp/features/quiz-detail/presentation/observationRows.kt` (NOUVEAU) — `data class InfoRow(val kind: InfoRowKind, val label: String, val value: String)` et `fun observationRows(observation: SpeciesObservation, formatter: LocaleFormatter): List<InfoRow>` : `Creator(creator ?: rightsHolder, license)`, `Place(countryName?, locality?)`, `Date(formatter.formatDate(eventDate))`, `Time(formatter.formatTime(eventTime))` **seulement si `eventTime != null`**, `Institution(institutionCode)` ; **chaque rangée est omise si sa donnée est absente ou blanche** ; `countryName = null` ⇒ **rangée pays masquée** (jamais un nom anglais GBIF) ; localisation et institution **jamais traduites** ; **`sourceUrl` jamais rendue** (absente du modèle). Zéro rangée ⇒ liste vide (la carte ne basculera pas, T376/T377). *(plan §D ; FR-004/FR-005/FR-013 ; D2/D6/D7 ; US2 #3/#4)*

- [x] T363 [US2] [mobile] **Tests du formateur et des rangées** : `shared/src/commonTest/.../features/quiz-detail/ObservationRowsTest.kt` (faux formateur injecté) — 4-5 rangées pleines ; chaque rangée absente masquée ; zéro rangée ⇒ liste vide ; pays inconnu ⇒ rangée masquée ; **heure absente ⇒ jamais « --:-- »** ; localisation/institution non traduites ; aucun libellé d'URL. `shared/src/androidHostTest/.../core/i18n/LocaleFormatterAndroidTest.kt` (NOUVEAU) — `FR`/`ES` ⇒ « France »/« Espagne », code invalide ⇒ `null`, date et heure rendues selon la locale, **formateur réutilisé sans état partagé** (deux appels consécutifs). `shared/src/iosTest/.../core/i18n/LocaleFormatterIosTest.kt` (NOUVEAU) — mêmes cas via `NSLocale`/`NSDateFormatter`. Gate : `./gradlew :shared:testAndroidHostTest --tests "*ObservationRowsTest" --tests "*LocaleFormatterAndroidTest"`. *(plan §G ; FR-004/FR-005)*

- [x] T364 [mobile] **GATE LOT E + commit** : `./gradlew :shared:testAndroidHostTest` et `./gradlew :shared:iosSimulatorArm64Test --tests "*LocaleFormatterIosTest"` verts, puis commit `feat(i18n): add locale-aware country, date and time formatting` (T361–T363). *(plan §Stratégie de branches et commits)*

**Checkpoint** : pays localisé sans nouvelle dépendance ; rangées pures, masquage une à une prouvé ; aucune valeur traduite à tort.

---

## Phase 3: B — Domaine, data et ViewModel du détail (US1/US2/US3) 🎯

**Goal** : un seul appel `getQuizDetail(id)`, un domaine propre au détail, un repli hors ligne **favori** et un ViewModel qui re-sollicite silencieusement tant que des espèces sont `PENDING`.

> ⚠️ **Prérequis bloquant** : **api T348** (OpenAPI + SDK 0.6.0 régénérés) doit avoir tourné sur le checkout `api/`. Ne pas écrire de DTO local ni d'appel HTTP ad hoc en attendant.

- [x] T365 [US2] [mobile] **Catalogue SDK** : `gradle/libs.versions.toml` — `plantaludum-apiSdk = "0.6.0"` (le SDK local reste `0.5.0` : substitution par `includeBuild`, précédent EXP-05). Preuve : `./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath` affiche `plantaludum-api-kotlin-sdk:0.6.0 -> project :sdk (by composite build)` ; `QuizzesApi.getQuizDetail` et les modèles du détail sont visibles. **Commit `build(deps): bump plantaludum api sdk to 0.6.0`**. *(plan §G ; FR-010 ; D9)*

- [x] T366 [US1] [mobile] **Domaine du détail et mappers** : `shared/src/commonMain/.../features/quiz-detail/domain/` (NOUVEAU) — `QuizDetail(id, name, type, authorName?, isOfficial, species)` ; `QuizDetailSpecies(taxonId, scientificName?, vernacularName?, availability: ObservationsAvailability, observations)` ; `SpeciesObservation(id, imageUrl, attributionText, licenseType, creator?, rightsHolder?, eventDate, eventTime?, countryCode?, locality?, institutionCode?)` ; `Availability` locale (`READY`/`PENDING`/`UNAVAILABLE`) ; `displayName` calqué sur `QuizSpecies` (vernaculaire non blanc, sinon scientifique) ; `QuizDetailMappers.kt` — DTO → domaine, **statut inconnu (valeur d'enum future) ⇒ `UNAVAILABLE`** (jamais un crash), `isOfficial` depuis `type == EDITORIAL`, espèces dans l'ordre servi ; `QuizDetail.toQuiz()` produit le `Quiz` attendu par `FavoriteRepository.toggle` (nom, auteur, `isOfficial`, une espèce par espèce du détail avec la **première** image comme `imageUrl`/attribution/licence). *(plan §B ; FR-003/FR-006 ; C-M5)*

- [x] T367 [US1] [mobile] **Data source réseau** : `shared/src/commonMain/.../features/quiz-detail/data/network/QuizDetailRemoteDataSource.kt` (NOUVEAU) — `suspend fun getQuizDetail(id: String): QuizDetailOutcome` via `apiClient.quizzes.getQuizDetail(id)` (**aucun paramètre**, chemin `/quizzes/{id}/detail`) ; `safeCall` écrase les statuts ⇒ **lire le statut HTTP** (`HttpResponse.status`) : `Found(dto)` (2xx), `NotFound` (404), `Failure(kind)` (réseau, timeout, 4xx/5xx) — motif `FavoriteRemoteDataSource` (EXP-05). *(plan §B ; FR-010 ; US1 #4)*

- [x] T368 [US1] [mobile] **Repository et repli hors ligne** : `features/quiz-detail/domain/QuizDetailRepository.kt` + `features/quiz-detail/data/repository/DefaultQuizDetailRepository.kt` (NOUVEAU) — `load(id): QuizDetailResult = Loaded(detail) | OfflineSnapshot(quiz) | NotFound | Error(kind)` ; appel réseau ; sur **échec réseau uniquement** et si `favoriteRepository.observeFavoriteQuizzes().first()` contient l'id ⇒ `OfflineSnapshot` (noms + **les images de l'instantané, une par espèce**, **sans** panneau d'informations ; bandeau `feed_offline` porté par l'écran) ; sinon `Error`. Un **non-favori** hors ligne ⇒ `Error` (retry). **Aucune écriture** : ni `TaxonMetadataResolver`, ni Room, ni `CacheMaintenanceDao` (invariant FR-012). KDoc : le repli lit la **première** image de l'instantané EXP-05, pas les trois (M-3, C-M6). *(plan §B ; FR-008/FR-012 ; D8 ; C-M6)*

- [x] T369 [mobile] **Injection** : `features/quiz-detail/di/QuizDetailModule.kt` (NOUVEAU) — data source, repository, ViewModel ; enregistrement dans `core/di/initKoin.kt`. *(plan §B)*

- [x] T370 [US2] [mobile] **ViewModel, états et relances** : `features/quiz-detail/presentation/` — `QuizDetailState` (`Loading` | `Content(detail, pendingRetries: Int, isFavorite: Boolean)` | `Snapshot(quiz, isFavorite)`) + `NotFound` + `Error(kind)` ; `QuizDetailAction` (`OnRetry`, `OnToggleFavorite`, `OnPlayClick`, `OnBack`) ; `QuizDetailViewModel` — chargement initial ⇒ `repository.load` ; si une espèce est `PENDING` et `pendingRetries < 3` : `delay(3_000)` puis re-`load` **silencieux** (jamais de retour à `Loading` ; l'état précédent est conservé si l'appel échoue et la boucle s'arrête) ; la nouvelle réponse **remplace** l'ancienne ; après la 3ᵉ relance, `PENDING` est **rendu** `UNAVAILABLE` (dérivation d'affichage, pas de mutation du domaine) ; `UNAVAILABLE` ⇒ aucune relance ; boucle dans `viewModelScope` (**annulée à la sortie**) ; `favoriteIds` collecté (store EXP-05) et `toggle(detail.toQuiz())` ; `OnPlayClick` ⇒ **un seul** événement `ShowComingSoon` (KDoc « Game epic hook » : branchement unique de l'épic Jeu) ; `OnRetry` repart de zéro. *(plan §C ; FR-003/FR-006/FR-007/FR-009/FR-014 ; D3/D5 ; C-M1/C-M4)*

- [x] T371 [mobile] **Tests data + ViewModel** : `commonTest/.../features/quiz-detail/` (NOUVEAU) — `QuizDetailMappersTest` (DTO → domaine, statut inconnu ⇒ `UNAVAILABLE`, `toQuiz()` : 1ʳᵉ image, `isOfficial`, auteur) ; `QuizDetailRemoteDataSourceTest` (`MockEngine` : 200 / 404 ⇒ `NotFound` / 500 / timeout / réseau ; chemin `/quizzes/{id}/detail` ; **aucun paramètre de requête**) ; `DefaultQuizDetailRepositoryTest` (réseau OK ; hors ligne + favori ⇒ `OfflineSnapshot` ; hors ligne + non-favori ⇒ `Error` ; **faux DAO strict ⇒ aucune écriture**) ; `QuizDetailViewModelTest` (temps virtuel : chargement ; `PENDING` ⇒ **3 relances à 3 s** puis rendu indisponible ; arrêt dès `READY` ; **arrêt à la sortie** (scope annulé) ; échec réseau en relance ⇒ état conservé, plus de relance ; `OnRetry` ; 404 ; toggle favori partagé, anonyme sans réseau ; `OnPlayClick` ⇒ un seul événement). Gate : `./gradlew :shared:testAndroidHostTest --tests "*QuizDetail*"`. *(plan §G ; FR-003/FR-006/FR-008/FR-014 ; US2 #2/#7 ; US3)*

- [x] T372 [mobile] **GATE LOT B + commit** : `./gradlew :shared:testAndroidHostTest` vert, puis commit `feat(quiz-detail): load a quiz detail from the api` (T366–T371 ; T365 a son propre commit). *(plan §Stratégie de branches et commits)*

**Checkpoint** : un seul appel SDK, domaine sans crash sur statut inconnu, repli favori sans écriture, relances bornées et annulées ; le cœur lit le store EXP-05.

---

## Phase 4: A + D + F — Entrée, écran, panneau et i18n (US1/US2/US4) 🎯

**Goal** : le tap sur une carte ouvre le détail depuis les trois écrans, l'onglet d'origine reste sélectionné, l'écran rend les 3 images et le panneau, et le bouton de jeu est un placeholder.

- [x] T373 [P] [US2] [mobile] **i18n** : `shared/src/commonMain/composeResources/values{,-en,-fr}/strings.xml` — **les trois dossiers** : `detail_action_start` (Start a game / Lancer une partie), `detail_species_count` (`%1$d species` / `%1$d espèces` — clé **distincte** de `feed_quiz_species_count` qui dit « plantes / plants », M-5 assumé), `detail_coming_soon`, `detail_images_loading`, `detail_not_found`, `detail_info_show` / `detail_info_hide` (libellé **avec l'état dans l'action**, US2 #6), `detail_info_title` ; réutilisées : `feed_image_unavailable`, `feed_cd_favorite`/`_remove`, `favorites_cd_back`, `feed_error*`, `feed_retry`, `feed_offline`, `feed_loading` ; libellé d'auteur : réutiliser `feed_cd_author` si le rendu « Par {auteur} » l'exige. Parité des trois dossiers vérifiée par diff (pas de clé orpheline). *(plan §F ; FR-011)*

- [x] T374 [US1] [mobile] **Entrée depuis la carte** : `features/explore/presentation/feed/components/QuizCard.kt` — `onQuizClick: () -> Unit = {}` + `Modifier.clickable` sur le conteneur (le `FavoriteButton` 48 dp consomme son propre clic — propagation Compose standard) ; **KDoc mis à jour** (« opening the detail screen », plus de no-op). `FeedAction.OnQuizClick(quizId)`, `SearchAction.OnQuizClick(quizId)` (navigation = effet d'UI : **ni les ViewModels ni leurs états ne changent**) ; `FeedScreenRoot`/`SearchScreenRoot`/`FavoritesScreenRoot` reçoivent `onQuizClick: (String) -> Unit` (motif `onFavoritesClick`). Gate : compilation + `./gradlew :shared:testAndroidHostTest --tests "*FeedViewModelTest" --tests "*SearchViewModelTest" --tests "*FavoritesViewModelTest"`. *(plan §A.1/§A.2 ; FR-001 ; US1 #1/#3)*

- [x] T375 [US1] [mobile] **Route à argument et onglet d'origine** : `app/shell/TopLevelDestination.kt` — `@Serializable data class QuizDetailRoute(val quizId: String, val origin: DetailOrigin)` et `enum class DetailOrigin { Explore, Search, Favorites }` (**première route à argument** du dépôt : `composable<QuizDetailRoute> { entry -> val route = entry.toRoute<QuizDetailRoute>() … }`) ; `app/shell/AppNavigationBar.kt` — sur `QuizDetailRoute`, sélectionner l'onglet de son `origin` (`Favorites` ⇒ Explorer, comme `FavoritesRoute`), sinon **aucun** onglet n'est sélectionné ; `app/shell/AppShell.kt` — pousser le détail **sur la pile de l'onglet d'origine** (`navigate(QuizDetailRoute(quizId, origin))`, **sans** `popUpTo`) tout en conservant `navigateToTab` (`saveState/restoreState` : un détail ouvert survit au changement d'onglet), `composable<QuizDetailRoute> { QuizDetailScreenRoot(quizId, origin, contentPadding = innerPadding, onBack = { nestedNav.popBackStack() }) }`, bottom bar visible ; les 3 racines câblent `onQuizClick`. **Commit `feat(explore): open the quiz detail from a quiz card`** (T373–T375). *(plan §A.3/§A.4/§A.5 ; FR-001 ; US1 #1/#2 ; C-M2)*

- [x] T376 [US2] [mobile] **Composants de l'écran** : `features/quiz-detail/presentation/components/` (NOUVEAU) —
  - `SpeciesDetailCard` : bloc noms de `QuizSpeciesCard` réutilisé (repli `displayName` identique au feed) ; `READY` ⇒ `LazyRow` d'`ObservationImageCard` (223 dp) ; `PENDING` ⇒ squelettes + `detail_images_loading` ; `UNAVAILABLE` ou liste vide ⇒ `feed_image_unavailable`.
  - `ObservationImageCard` : `var showInfo by rememberSaveable { mutableStateOf(false) }` **par carte** ; tap ⇒ bascule Default ↔ `InformationPanel` ; `contentDescription` localisé **avec l'état dans l'action** (`detail_info_show`/`detail_info_hide`) ; Default = image + `ImageAttribution` (attribution conservée, US2 #5) ; **zéro rangée ⇒ aucune bascule** (M-6 : ne pas annoncer un toggle inopérant).
  - `InformationPanel` : `detail_info_title` + `observationRows(observation, LocaleFormatter)` ; panneau parcouru **en un groupe** (accessibilité) ; icônes `CircleUserRound`, `Earth`, `Calendar`, `Clock4`, `Database` (+ chevron) — **Lucide vérifiées**, sinon tracé local (T360).
  - `PlayButton` : plein largeur, sur le dégradé bas d'écran (`890:4578`), `detail_action_start`, **un seul** `onPlayClick` transmis.
  *(plan §D ; FR-002/FR-003/FR-004/FR-007 ; D4/D7 ; C-M5/C-M7 ; US2 #3/#5/#6)*

- [x] T377 [US2] [mobile] **Écran et états** : `features/quiz-detail/presentation/QuizDetailScreen.kt` (NOUVEAU) — `Scaffold` + `TopAppBar` medium : titre = nom, supporting « Par {auteur} » **ou** `OfficialBadge` (EDITORIAL) **ou** rien, retour `ArrowLeft` (`favorites_cd_back`), action finale **cœur seul** (`FavoriteButton` réutilisé, 48 dp) — **l'icône `97:2812` n'est pas rendue** ; ligne « N espèces » (`detail_species_count`) ; `LazyColumn` de `SpeciesDetailCard` ; `PlayButton` ancré en bas en tenant compte de la bottom bar (`contentPadding`) ; états via les composables du feed : `Loading`, `Error` + retry, **`NotFound`** (`detail_not_found` + retour, ni crash ni écran vide), `Snapshot` + bandeau `feed_offline` **sans panneau** ; `ShowComingSoon` ⇒ snackbar `detail_coming_soon` (**aucune navigation morte**) ; retour système fonctionnel. `QuizDetailScreenRoot` collecte l'état et le `favoriteIds`. *(plan §D ; FR-002/FR-007/FR-008/FR-009 ; US1 #4 ; US2 #1/#2 ; US3 #4 ; US4 #1/#2)*

- [x] T378 [mobile] **Tests de non-régression et règle d'onglet** : `commonTest/.../features/quiz-detail/DetailOriginTest.kt` (NOUVEAU, **pur** — aucune infra Compose dans le dépôt, M-4) : `origin → onglet sélectionné` (Explore ⇒ Explorer, Search ⇒ Rechercher, Favorites ⇒ Explorer) et « aucun `origin` (route de tab) ⇒ aucun onglet forcé » ; extraire la règle dans une fonction pure consommée par `AppNavigationBar` (ex. `fun selectedTabFor(origin: DetailOrigin?): TopLevelDestination?`). `FeedViewModelTest`/`SearchViewModelTest`/`FavoritesViewModelTest` : **assertions existantes intactes** (seuls les constructeurs/fakes d'écran changent). Gate : `./gradlew :shared:testAndroidHostTest`. **Commit `feat(quiz-detail): add the quiz detail screen`** (T376–T378). *(plan §G, §Risques ; FR-001/FR-002 ; C-M2 ; M-4)*

**Checkpoint** : trois points d'entrée, onglet d'origine correct (testé), écran complet avec squelette/indisponible/404/offline, panneau à rangées masquées, placeholder de jeu.

---

## Phase 5: Gates, validation et clôture

- [x] T379 [mobile] **Gates transverses** : `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` (**obligatoire**, seul exécuteur de l'`actual` iOS), `./gradlew :androidApp:assembleDebug`. **Non-régression** : Explorer (contenu, ordre, cache, hors ligne), Rechercher (FTS, filtres/tris, reset) et favoris (cœur, file, merge) passent **sans modification d'assertion** (adaptations de constructeurs/fakes uniquement). L'échec `SharedCommonTest.gbifOccurrenceTest` est toléré **s'il se reproduit à l'identique sur `main`** (environnemental, consigné). *(plan §G ; FR-001/FR-011)*

- [x] T380 [mobile] **Quickstart** : `mobile/specs/006-detail-quiz/quickstart.md` (NOUVEAU, **en implement** — la phase `tasks` n'écrit que `tasks.md`) — reprendre **V1–V12** (tableau du plan §Validation) en étapes numérotées : prérequis (API EXP-04 de branche servie — `mvn -DskipTests install` puis instance ; **migration `observation-3`/`-4` appliquée** ; SDK 0.6.0 via `includeBuild` ; seeds ; comptes A/B et `$TOKEN` pour les cas `FRIEND`/`PRIVATE`), commandes de build, état attendu par étape, et points de contrôle visuels (attribution sur la vue Default, rangées absentes, pays localisé, `HH:mm`). Y consigner les résultats de T381. *(plan §Validation ; constitution)*

- [ ] T381 [mobile] **Validation sur appareil/émulateur V1–V12** : (V1) anonyme, tap Explorer ⇒ détail complet, retour ⇒ même position ; (V2) depuis Rechercher et les favoris, onglet sélectionné correct (Explorer/Rechercher/Explorer) ; (V3) quiz seedé : jusqu'à 3 images/espèce, tap ⇒ panneau à 4-5 rangées si données, re-tap ⇒ image, attribution visible ; (V4) *Lotus corniculatus* jamais rafraîchi : squelette puis images (≤ 3 relances), quitter pendant les relances ⇒ plus d'appels ; (V5) occurrence sans heure/localisation : rangées absentes, pas de trou ; (V6) pays dans la langue de l'appareil (FR/EN), localisation non traduite ; (V7) cœur depuis le détail cohérent avec les listes, anonyme sans réseau ; (V8) hors ligne : détail d'un favori (instantané, **une image par espèce**, bandeau, pas de panneau) / non-favori ⇒ erreur + retry ; (V9) quiz devenu invisible ⇒ 404 ⇒ message + retour ; (V10) « Lancer une partie » ⇒ snackbar, aucune navigation ; (V11) TalkBack, thèmes clair/sombre, changement d'onglet depuis le détail puis retour ; (V12) espèce sans noms (ids factices des seeders) ⇒ repli `displayName` + « image indisponible ». **Si aucun appareil n'est attaché, marquer bloquée — ne pas cocher.** *(plan §Validation ; FR-001..FR-014)*

- [x] T382 [mobile] **Flow-backs** : `specs/001-parcourir-quiz-disponibles/spec.md` FR-013 (« le tap NE DOIT PAS ouvrir le détail ») ⇒ **supersédée**, pointe vers `006` ; `specs/002-rechercher-quiz/spec.md` FR-011 amendée (navigation vers le détail **livrée**) ; `specs/005-quiz-favoris/spec.md` § Hors périmètre ⇒ détail **livré**, pointe vers `006` ; **KDoc `QuizCard`** déjà corrigé en T374 (vérifier) ; retour Figma : icône `97:2812` et organe non rendus, états squelette/indisponible à réintégrer au design si la maquette est reprise. *(plan §Ordre d'exécution 6 ; checklist §5)*

- [x] T383 [mobile] **Clôture** : cocher `checklists/requirements.md` (sections à cocher en implement) ; consigner dans `tasks.md` (§Implémentation) commits et SHAs, chiffres réels des gates, dérive SDK (`dependencyInsight`), résultats V1–V12 et écarts ; rappeler les **conditions de merge** (aucune sans accord du lead, gates vertes, `/speckit.analyze` sans divergence critique/élevée) et l'**ordre de déploiement** : **API EXP-04 déployée avec sa migration AVANT l'app**, SDK api 0.6.0 **non publié** (consommé par `includeBuild`), publication différée à la mise en production. `git add` **par chemins explicites**. *(plan §Risques/§Ordre d'exécution ; constitution)*

**Checkpoint final** : gates vertes (ou échec GBIF pré-existant identifié), V1–V12 faits ou explicitement bloqués, flow-backs consignés, aucun merge non décidé.

---

## Dependencies & Execution Order

- **Phase 1 (T360)** immédiate.
- **Phase 2 (T361–T364)** **avant tout le reste** : indépendante de l'API et du SDK, elle livre la logique testable (pays, date, heure, rangées) et débloque T376.
- **Phase 3 (T365–T372)** après **api T348** (SDK 0.6.0 régénéré) : T365 (catalogue) → T366 → T367 (∥ T366) → T368 → T369 → T370 → T371 → T372. T368 exige T366–T367 ; T370 exige T368 ; T371 exige tout.
- **Phase 4 (T373–T378)** après la phase 3 : T373 ∥ T376 (ressources vs composants, mais T376 consomme les clés) ; T374 ∥ T375 (carte/racines vs route/barre) ; T376 → T377 ; T377 exige T373, T376, T370 ; T378 en clôture de phase.
- **Phase 5 (T379–T383)** : T379 après T378 ; T380 avant T381 ; T381 après T379 et une **API EXP-04 déployée** ; T382/T383 après validation (T382 peut être partiellement fait plus tôt pour les specs de flux).
- **Parallèle** : T361 ∥ T362 (formateur vs rangées) ; T373 ∥ T374 ; T380 (docs) ∥ T379 (gates).
- **Couplage api** : `[miroir api T320–T356]` — l'écran **ne compile pas** sans api T348 ; les statuts `READY/PENDING/UNAVAILABLE`, les 3 observations par espèce, `countryCode` seul et l'absence de `sourceUrl` sont **imposés** par le contrat api (T344/T347) ; la validation V4 exige une API dont le read-through n'a pas encore rafraîchi le taxon choisi.

## Implementation Strategy

- **MVP First** : phase 2 (formateur + rangées) livrable seule et sans dépendance ; puis le chemin data (phase 3) avec **un** appel SDK ; enfin l'UI et la navigation (phase 4).
- **Incremental Delivery** : un commit par lot vert ; aucun commit sans gate verte ; `QuizDetailViewModelTest`/`FeedViewModelTest`/`SearchViewModelTest`/`FavoritesViewModelTest` gardent leurs assertions.
- **Une seule source de vérité pour le cœur** : le store EXP-05 (`favoriteIds`, `toggle`), `QuizDetail.toQuiz()` en dérivé — **aucune** nouvelle persistance, **aucune** écriture du cache taxon.
- **Pas de polling au-delà de 3 relances** (C-M1/C-M4) : `PENDING` ⇒ ≤ 3 × 3 s, `UNAVAILABLE` ⇒ aucune relance.
- Aucun merge sans tests du périmètre + revue de diff + flow-back.

## Notes

- **Aucune migration Room** (v4 inchangée), **aucune nouvelle dépendance** (pas de `kotlinx-datetime`, formateur `expect/actual` en `java.text`/`NSDateFormatter`).
- **Chemin et package de la feature** : répertoire `shared/src/commonMain/kotlin/org/plantaludum/mobileapp/features/quiz-detail/`, déclaré sous le package `org.plantaludum.mobileapp.features` + segment `quiz-detail` (le segment est écrit entre backticks en Kotlin, exactement comme le segment `debug-profile` existant) ; les paquets de test suivent le même répertoire (`commonTest/.../features/quiz-detail/`). Le plan §Project Structure et §G écrivent alternativement `quiz-detail` et `quizdetail` : le répertoire à tiret fait foi, sans second paquet.
- **M-2 assumé et reformulé** : « aucune image du détail n'est mise en cache par cette feature ; seul l'instantané favori EXP-05, déjà existant, conserve la **première** image » (FR-003 vs FR-006/FR-008).
- **M-3 assumé** : hors ligne, l'instantané rend **une** image par espèce (pas trois) et **pas** de panneau (C-M6) — V8 le constate.
- **M-5 assumé** : `detail_species_count` reste distinct de `feed_quiz_species_count` (« espèces » vs « plantes »).
- **M-6 encodé** : zéro rangée d'information ⇒ **le tap ne bascule pas** et le toggle n'est pas annoncé.
- **M-7 assumé (non traité)** : aucun timeout client dédié au détail cette tranche ; seule l'attente **serveur** est bornée (4 s), d'où « ≤ ~5 s ». Risque résiduel documenté, à trancher si un incident le révèle.
- **M-8 / M-9 non bloquants** : pas de `SC-xxx` (les Acceptance Scenarios et V1–V12 en tiennent lieu) ; `plan.md` l. 3 dit encore « PROPOSÉ » — **non corrigé** ici, l'instruction n'autorise que `tasks.md`.
- **Formulation à corriger en implement** : US1 #4 parle d'un quiz « supprimé entre-temps » alors qu'aucune suppression n'existe (hors périmètre) — le 404 couvre l'inconnu **et** l'invisible ; consigner la reformulation plutôt que réécrire la spec (M-9 / note de checklist).
- `implement` ne démarre qu'après validation de ces tâches et `/speckit.analyze` sans divergence critique/élevée ; il se fait dans **la même session** que cette phase, l'utilisateur relisant à la **gate 3**.

## Implémentation (branche `feat/exp-04-detail-quiz`, 2026-12-09)

Branche locale créée depuis `main@ffdf48d` (arbre propre), **non mergée, non poussée** (gate 3 = revue utilisateur). `git add` par chemins explicites uniquement.

### Commits

| Sha | Message | Tâches |
|---|---|---|
| `63692f7` | `docs(exp-04): add quiz detail spec, plan, tasks and checklist` | T360 (+ statut de `plan.md`) |
| `bd3ed27` | `feat(i18n): add locale-aware country, date and time formatting` | T361–T364 (avec le modèle `SpeciesObservation`, requis par les rangées) |
| `c6c0adb` | `build(deps): bump plantaludum api sdk to 0.6.0` | T365 |
| `3a27524` | `feat(quiz-detail): load a quiz detail from the api` | T366–T372 |
| `59d00f6` | `feat(quiz-detail): add the quiz detail screen` | T373, T376, T377 (+ `QuizCard.onQuizClick`, `FavoriteButton` en `internal`) |
| `5f486c9` | `feat(explore): open the quiz detail from a quiz card` | T374, T375, T378 |
| (ce commit) | `docs(exp-04): record the mobile implementation and flow-back` | T379, T380, T382, T383 |

### Gates (commandes et chiffres réels)

| Commande | Résultat |
|---|---|
| `./gradlew :shared:testAndroidHostTest` (lot E) | 172, 0 échec |
| `./gradlew :shared:testAndroidHostTest` (final) | **191 tests, 0 échec** |
| `./gradlew :shared:iosSimulatorArm64Test` (final) | 197 tests, **1 échec : `SharedCommonTest.gbifOccurrenceTest`** (certificat GBIF de production, même échec documenté depuis EXP-05 ; non rejoué sur `main` dans cette session). `LocaleFormatterIosTest` 5/5 |
| `./gradlew :androidApp:assembleDebug` | succès |
| `dependencyInsight` | `plantaludum-api-kotlin-sdk:0.6.0 -> project :sdk` |

Tests ajoutés : `ObservationRowsTest` 8, `LocaleFormatterAndroidTest` 5 (`androidHostTest`), `LocaleFormatterIosTest` 5 (`iosTest`), `QuizDetailDataTest` 8 (data source `MockEngine`, mappers, repository), `QuizDetailViewModelTest` 9 (temps virtuel), `DetailOriginTest` 2. Aucune assertion existante modifiée.

### Ce qui est vérifié localement / ce qui reste à l'utilisateur

- **Vérifié** : logique pure (rangées, formats, pays), data (chemin `/quizzes/{id}/detail`, statuts HTTP, repli favori hors ligne, aucune écriture), ViewModel (3 relances à 3 s, arrêt à `READY`, à la sortie, sur échec ; 404 ; favori partagé ; un seul événement « bientôt disponible »), règle `origin → onglet`, compilation Android et iOS, APK.
- **T381 — V1–V12 : non jouée, en attente de l'utilisateur** (aucun appareil piloté). Rendu de l'écran, panneau, squelettes, TalkBack, thèmes : sans infra de test Compose dans le dépôt, ces points reposent sur V1–V12 (`quickstart.md`).

### Écarts par rapport aux tâches

- **T361** : `LocaleFormatter` est une **interface** commune, implémentée par `expect object PlatformLocaleFormatter`, pour que `observationRows` reçoive un faux formateur en test (un `expect object` ne se remplace pas). L'heure est rendue `HH:mm` en code commun sur les deux plates-formes ; seules la date et le pays passent par `java.text`/`java.util` et Foundation.
- **T367** : un échec réseau (exception) devient `NO_INTERNET` ; le repli hors ligne s'applique à `NO_INTERNET` et `REQUEST_TIMEOUT` seulement (jamais à un 5xx).
- **T370** : une relance qui échoue arrête la boucle, garde le détail affiché et montre comme « image indisponible » les espèces encore `PENDING`.
- **T373** : `detail_species_count` est un `plurals` ; clé ajoutée `detail_by_author` (« Par {auteur} »), car `feed_cd_author` est un libellé de lecteur d'écran.
- **T374** : `FavoritesAction.OnQuizClick` ajoutée (même motif que `FeedAction`/`SearchAction`) ; les trois ViewModels ignorent l'action (navigation = racine d'écran).
- **T375** : `DetailOrigin.selectedTab()` porte la règle ; `AppNavigationBar` lit l'`origin` de l'entrée courante.
- **M-7** (timeout client) : non traité, comme prévu.

### Ordre de déploiement (rappel, non exécuté)

API EXP-04 déployée **avec** `observation-3`/`-4` et le backfill ⇒ app. Le SDK api 0.6.0 n'est **pas publié** : l'app se construit via `includeBuild("../api/sdk")` sur un checkout api qui contient EXP-04. Aucun merge sans accord du lead, gates vertes et `/speckit.analyze` sans divergence critique/élevée.

## Retours de gate 3 (2026-12-10)

L'utilisateur a validé l'app sur la branche et remonté quatre points, corrigés avant merge (même branche, aucune modification de l'API ni du SDK 0.6.0).

| # | Retour | Cause | Correction | Commit |
|---|---|---|---|---|
| 1 | Rechercher : la liste revient en haut au retour d'un détail (V2) | `SearchScreen` avait un `LaunchedEffect(state.term)` qui faisait défiler en haut ; l'écran rentre en composition au retour, l'effet se relançait avec le même terme et écrasait la position restaurée par le `LazyListState` | le retour en haut est l'événement ponctuel `scrollToTopEvents` du ViewModel, émis au redémarrage d'une première page (nouveau terme, filtre, tri), sans rejeu ; test `SearchViewModelTest.aNewTermAsksForTheTopOnceAndAReturningScreenGetsNoReplay` | `98473d1` |
| 2 | Toute la carte ouvrait le détail | `clickable` sur la colonne entière de `QuizCard` | `clickable` sur le bloc titre de l'en-tête seulement (nom, nombre de plantes, auteur), rôle bouton et libellé `feed_cd_open_quiz` (3 dossiers) ; le carrousel ne navigue plus ; aucun test existant ne supposait la carte entière cliquable (pas d'infra Compose) | `f13f581` |
| 3 | Un quiz liké s'affichait non liké sur le détail | `QuizDetailViewModel` copiait `quizId in favoriteIds` **avant** la requête ; si le store Room émettait pendant le chargement (état `Loading`), l'émission était ignorée | mobile seul, sans champ `isLiked` (EXP-05 Q6=A, store unique) : `state` = `combine(état d'écran, favoriteIds)` ; tests `aFavoriteThatTheStoreReportsDuringTheRequestIsShownLiked` (échoue sur l'ancien ViewModel, vérifié) et `theHeartFollowsTheStoreAfterTheDetailIsShown` | `e2fcd47` |
| 4 | Panneau « Informations » | — | `InfoRow` : `Place(pays, localité)` affichée sur deux lignes, `When(date, heure)` sur une ligne, `Institution` ; ligne créateur•licence retirée (déjà sous l'image) ; aucun libellé devenu inutile ; `ObservationRowsTest` réécrit | `92755a8` |

Flow-back : `spec.md` (FR-001, FR-004, FR-006, US1 #1, US2, § Retours de gate 3) et `quickstart.md` (V1, V2, V3, V7) mis à jour dans le commit de clôture.

### Gates après correction

| Commande | Résultat |
|---|---|
| `./gradlew :shared:testAndroidHostTest` | **195 tests, 0 échec** |
| `./gradlew :shared:iosSimulatorArm64Test` | 201 tests, 1 échec : `SharedCommonTest.gbifOccurrenceTest` (préexistant, certificat GBIF) |
| `./gradlew :androidApp:assembleDebug` | succès |

À refumer par l'utilisateur : V1 (zone cliquable), V2 (position de Rechercher au retour), V3 (panneau), V7 (cœur d'un quiz déjà liké).
